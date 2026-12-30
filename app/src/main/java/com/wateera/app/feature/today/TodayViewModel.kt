package com.wateera.app.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.*
import com.wateera.app.domain.engine.StreakAndAnalyticsEngine
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HabitItemUi(
    val habit: HabitEntity,
    val doneToday: Boolean,
    val currentStreak: Int
)

data class TodayUiState(
    val selectedDayOffset: Int = 0,
    val tasks: List<TaskEntity> = emptyList(),
    val todayEvents: List<CalendarEventEntity> = emptyList(),
    val habits: List<HabitItemUi> = emptyList(),
    val continueProject: ProjectEntity? = null,
    val continueNote: NoteEntity? = null,
    val completedDaily: Int = 0,
    val totalDaily: Int = 1,
    val bestStreak: Int = 0,
    val searchQuery: String = "",
    val selectedArea: String = "ALL",
    val showAreaFilters: Boolean = false,
    val focusSecondsRemaining: Int = 25 * 60,
    val focusPresetMinutes: Int = 25,
    val focusRunning: Boolean = false
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val calendarRepo: CalendarRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository
) : ViewModel() {
    private val _selectedDayOffset = MutableStateFlow(0)
    private val _search = MutableStateFlow("")
    private val _area = MutableStateFlow("ALL")
    private val _showAreaFilters = MutableStateFlow(false)
    private val _focusSeconds = MutableStateFlow(25 * 60)
    private val _focusPreset = MutableStateFlow(25)
    private val _focusRunning = MutableStateFlow(false)
    private var timerJob: Job? = null

    private val coreDataFlow = combine(
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        habitRepo.observeLogs(),
        calendarRepo.observeEvents(),
        planningRepo.observeProjects()
    ) { tasks, habits, logs, events, projects ->
        CoreBundle(tasks, habits, logs, events, projects)
    }

    private val filterFlow = combine(_selectedDayOffset, _search, _area, _showAreaFilters) { off, q, a, show ->
        FilterBundle(off, q, a, show)
    }

    private val timerFlow = combine(_focusSeconds, _focusPreset, _focusRunning) { sec, preset, run ->
        Triple(sec, preset, run)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreDataFlow,
        knowledgeRepo.observeNotes(),
        filterFlow,
        timerFlow
    ) { core, notes, filt, timer ->
        val todayEpoch = LocalDate.now().toEpochDay()
        val selectedEpoch = todayEpoch + filt.dayOffset
        val q = filt.search.trim().lowercase()

        val habitItems = core.habits.map { h ->
            val days = core.logs.filter { it.habitId == h.id }.map { it.epochDay }.toSet()
            HabitItemUi(h, days.contains(todayEpoch), StreakAndAnalyticsEngine.computeCurrentStreak(days, todayEpoch))
        }

        val dayTasks = core.tasks.filter { t ->
            val areaOk = filt.area == "ALL" || t.lifeArea.equals(filt.area, ignoreCase = true)
            val queryOk = q.isBlank() || t.title.lowercase().contains(q) || t.notes.lowercase().contains(q) || t.lifeArea.lowercase().contains(q)
            val dateOk = if (filt.dayOffset == 0) {
                t.dueEpochDay == null || t.dueEpochDay <= todayEpoch
            } else {
                t.dueEpochDay == selectedEpoch
            }
            areaOk && queryOk && (q.isNotBlank() || dateOk)
        }

        val dayEvents = core.events.filter { it.epochDay == selectedEpoch }
        val completedTasks = dayTasks.count { it.isCompleted }
        val completedHabits = habitItems.count { it.doneToday }
        val totalDaily = (dayTasks.size + habitItems.size).coerceAtLeast(1)

        TodayUiState(
            selectedDayOffset = filt.dayOffset,
            tasks = dayTasks,
            todayEvents = dayEvents,
            habits = habitItems,
            continueProject = core.projects.firstOrNull(),
            continueNote = notes.firstOrNull(),
            completedDaily = completedTasks + completedHabits,
            totalDaily = totalDaily,
            bestStreak = habitItems.maxOfOrNull { it.currentStreak } ?: 0,
            searchQuery = filt.search,
            selectedArea = filt.area,
            showAreaFilters = filt.showFilters,
            focusSecondsRemaining = timer.first,
            focusPresetMinutes = timer.second,
            focusRunning = timer.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun shiftDay(delta: Int) { _selectedDayOffset.value = (_selectedDayOffset.value + delta).coerceIn(-7, 14) }
    fun resetToToday() { _selectedDayOffset.value = 0 }
    fun updateSearch(q: String) { _search.value = q }
    fun selectArea(a: String) { _area.value = a }
    fun toggleAreaFilters() { _showAreaFilters.value = !_showAreaFilters.value }
    fun toggleTask(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleCompleteWithRecurrence(task) }
    fun toggleHabit(habitId: String) = viewModelScope.launch { habitRepo.toggleToday(habitId) }

    fun setFocusPreset(minutes: Int) {
        timerJob?.cancel()
        _focusRunning.value = false
        _focusPreset.value = minutes
        _focusSeconds.value = minutes * 60
    }

    fun toggleFocusTimer() {
        if (_focusRunning.value) {
            _focusRunning.value = false
            timerJob?.cancel()
        } else {
            if (_focusSeconds.value <= 0) _focusSeconds.value = _focusPreset.value * 60
            _focusRunning.value = true
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_focusRunning.value && _focusSeconds.value > 0) {
                    delay(1_000)
                    _focusSeconds.value = (_focusSeconds.value - 1).coerceAtLeast(0)
                }
                _focusRunning.value = false
            }
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        _focusRunning.value = false
        _focusSeconds.value = _focusPreset.value * 60
    }

    private data class CoreBundle(
        val tasks: List<TaskEntity>,
        val habits: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val events: List<CalendarEventEntity>,
        val projects: List<ProjectEntity>
    )
    private data class FilterBundle(val dayOffset: Int, val search: String, val area: String, val showFilters: Boolean)
}
