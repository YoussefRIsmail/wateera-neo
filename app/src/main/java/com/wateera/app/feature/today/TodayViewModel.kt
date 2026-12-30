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

data class HabitItemUi(val habit: HabitEntity, val doneToday: Boolean, val currentStreak: Int)

data class TodayUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitItemUi> = emptyList(),
    val searchQuery: String = "",
    val selectedArea: String = "ALL",
    val globalMatchCount: Int = 0,
    val focusSecondsRemaining: Int = 25 * 60,
    val focusRunning: Boolean = false
) {
    val totalDaily: Int get() = tasks.size + habits.size
    val completedDaily: Int get() = tasks.count { it.isCompleted } + habits.count { it.doneToday }
    val bestStreak: Int get() = habits.maxOfOrNull { it.currentStreak } ?: 0
    val filteredTasks: List<TaskEntity>
        get() = tasks.filter { t ->
            (selectedArea == "ALL" || t.lifeArea.equals(selectedArea, true)) &&
                (searchQuery.isBlank() || t.title.contains(searchQuery, true) || t.notes.contains(searchQuery, true))
        }
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val knowledgeRepo: KnowledgeRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val areaFlow = MutableStateFlow("ALL")
    private val focusSecFlow = MutableStateFlow(25 * 60)
    private val focusRunFlow = MutableStateFlow(false)
    private var timerJob: Job? = null

    private val dataFlow = combine(
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        habitRepo.observeLogs(),
        knowledgeRepo.observeNotes(),
        knowledgeRepo.observeResources()
    ) { tasks, habits, logs, notes, resources ->
        val today = LocalDate.now().toEpochDay()
        val byHabit = logs.groupBy { it.habitId }
        val hItems = habits.map { h ->
            val days = byHabit[h.id].orEmpty().map { it.epochDay }.toSet()
            HabitItemUi(h, days.contains(today), StreakAndAnalyticsEngine.computeCurrentStreak(days, today))
        }
        Triple(tasks, hItems, notes to resources)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        dataFlow, queryFlow, areaFlow, focusSecFlow, focusRunFlow
    ) { (tasks, hItems, nr), q, area, sec, running ->
        val (notes, resources) = nr
        val matches = if (q.isBlank()) 0 else {
            tasks.count { it.title.contains(q, true) } +
                hItems.count { it.habit.title.contains(q, true) } +
                notes.count { it.title.contains(q, true) || it.content.contains(q, true) } +
                resources.count { it.title.contains(q, true) || it.url.contains(q, true) }
        }
        TodayUiState(tasks, hItems, q, area, matches, sec, running)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun updateSearch(q: String) { queryFlow.value = q }
    fun selectArea(area: String) { areaFlow.value = area }
    fun toggleTask(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleCompleteWithRecurrence(task) }
    fun toggleHabit(habitId: String) = viewModelScope.launch { habitRepo.toggleToday(habitId) }

    fun toggleFocusTimer() {
        if (focusRunFlow.value) {
            timerJob?.cancel()
            focusRunFlow.value = false
        } else {
            focusRunFlow.value = true
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (focusSecFlow.value > 0 && focusRunFlow.value) {
                    delay(1000L)
                    focusSecFlow.value = (focusSecFlow.value - 1).coerceAtLeast(0)
                }
                focusRunFlow.value = false
            }
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        focusRunFlow.value = false
        focusSecFlow.value = 25 * 60
    }
}
