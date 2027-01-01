package com.wateera.app.feature.today

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.focus.FocusSessionManager
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.*
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.engine.StreakAndAnalyticsEngine
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class HabitItemUi(
    val habit: HabitEntity,
    val doneToday: Boolean,
    val currentStreak: Int
)

@Immutable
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
    val focusRunning: Boolean = false,
    val focusLinkedTaskTitle: String = ""
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prefsStore: UserPreferencesStore,
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val calendarRepo: CalendarRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository,
    private val focusManager: FocusSessionManager,
    private val trashCoordinator: TrashUndoCoordinator
) : ViewModel() {
    private val _selectedDayOffset = MutableStateFlow(0)
    private val _search = MutableStateFlow("")
    private val _area = MutableStateFlow("ALL")
    private val _showAreaFilters = MutableStateFlow(false)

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

    private val metaFlow = combine(knowledgeRepo.observeNotes(), prefsStore.prefsFlow) { notes, prefs ->
        Pair(notes, prefs)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreDataFlow,
        metaFlow,
        filterFlow,
        focusManager.state
    ) { core, meta, filt, focus ->
        val notes = meta.first
        val prefs = meta.second
        val todayEpoch = LocalDate.now().toEpochDay()
        val selectedEpoch = todayEpoch + filt.dayOffset
        val q = filt.search.trim().lowercase()

        val habitItems = core.habits.map { h ->
            val days = core.logs.filter { it.habitId == h.id }.map { it.epochDay }.toSet()
            HabitItemUi(
                habit = h,
                doneToday = days.contains(selectedEpoch),
                currentStreak = StreakAndAnalyticsEngine.computeCurrentStreak(
                    days,
                    todayEpoch,
                    prefs.streakFreezeActive,
                    prefs.streakFreezeStartEpochDay
                )
            )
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
            focusSecondsRemaining = focus.remainingSeconds,
            focusPresetMinutes = focus.presetMinutes,
            focusRunning = focus.isRunning,
            focusLinkedTaskTitle = focus.linkedTaskTitle
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun shiftDay(delta: Int) { _selectedDayOffset.value = (_selectedDayOffset.value + delta).coerceIn(-7, 14) }
    fun resetToToday() { _selectedDayOffset.value = 0 }
    fun updateSearch(q: String) { _search.value = q }
    fun selectArea(a: String) { _area.value = a }
    fun toggleAreaFilters() { _showAreaFilters.value = !_showAreaFilters.value }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch {
        taskRepo.toggleCompleteWithRecurrence(task)
        if (!task.isCompleted) {
            WateeraAlarmScheduler.cancelTaskAlarm(appContext, task.id)
        } else {
            WateeraAlarmScheduler.scheduleTaskAlarm(appContext, task.copy(isCompleted = false))
        }
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun snoozeTaskToTomorrow(task: TaskEntity) = viewModelScope.launch {
        taskRepo.rescheduleToTomorrow(task.id)
        WateeraAlarmScheduler.scheduleTaskAlarm(appContext, task.copy(dueEpochDay = LocalDate.now().plusDays(1).toEpochDay()))
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun toggleHabit(habitId: String) = viewModelScope.launch {
        val targetEpoch = LocalDate.now().toEpochDay() + _selectedDayOffset.value
        habitRepo.toggleOnDate(habitId, targetEpoch)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun saveHabit(existing: HabitEntity?, title: String, category: String, weeklyTargetDays: Int, targetDays: Int) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val entity = existing?.copy(
            title = title.trim(),
            category = category.ifBlank { "Personal" },
            weeklyTargetDays = weeklyTargetDays.coerceIn(1, 7),
            targetDays = targetDays.coerceIn(7, 365),
            updatedAtUtc = System.currentTimeMillis()
        ) ?: HabitEntity(
            title = title.trim(),
            category = category.ifBlank { "Personal" },
            weeklyTargetDays = weeklyTargetDays.coerceIn(1, 7),
            targetDays = targetDays.coerceIn(7, 365),
            toneIndex = (title.length % 3)
        )
        habitRepo.saveHabit(entity)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun deleteHabit(habit: HabitEntity) = viewModelScope.launch {
        habitRepo.deleteHabit(habit.id)
        trashCoordinator.notifyDeleted("HABIT", habit.id, habit.title, habit.category)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun commitMorningRitual(selectedTaskIds: Set<String>, quickNewTitle: String) = viewModelScope.launch {
        val today = LocalDate.now().toEpochDay()
        if (quickNewTitle.isNotBlank()) {
            taskRepo.save(
                TaskEntity(
                    title = quickNewTitle.trim(),
                    lifeArea = "Work",
                    priority = PriorityLevel.HIGH.name,
                    status = ItemStatus.NEXT.name,
                    dueEpochDay = today
                )
            )
        }
        val active = taskRepo.observeActive().first()
        active.filter { it.id in selectedTaskIds }.forEach { t ->
            taskRepo.save(t.copy(priority = PriorityLevel.HIGH.name, dueEpochDay = today, status = ItemStatus.NEXT.name))
        }
        prefsStore.markMorningRitualDone()
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun dismissMorningRitual() = viewModelScope.launch { prefsStore.markMorningRitualDone() }
    fun dismissEveningRitual() = viewModelScope.launch { prefsStore.markEveningRitualDone() }

    fun carryOverUnfinishedToTomorrow(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
        val moved = taskRepo.carryOverUnfinishedTodayToTomorrow()
        prefsStore.markEveningRitualDone()
        WateeraWidgetProvider.requestUpdate(appContext)
        onDone(moved)
    }

    fun setFocusPreset(minutes: Int) = focusManager.setPreset(minutes)
    fun toggleFocusTimer() = focusManager.toggleStartPause()
    fun resetFocusTimer() = focusManager.reset()
    fun startFocusOnTask(task: TaskEntity, minutes: Int = 25) = focusManager.startForTask(task.id, task.title, minutes)

    private data class CoreBundle(
        val tasks: List<TaskEntity>,
        val habits: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val events: List<CalendarEventEntity>,
        val projects: List<ProjectEntity>
    )
    private data class FilterBundle(val dayOffset: Int, val search: String, val area: String, val showFilters: Boolean)
}
