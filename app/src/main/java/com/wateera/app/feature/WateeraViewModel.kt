package com.wateera.app.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.BuildConfig
import com.wateera.app.core.database.*
import com.wateera.app.core.datastore.UserPreferencesStore
import com.wateera.app.core.datastore.UserPrefs
import com.wateera.app.core.update.AppUpdateChecker
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.data.repository.WateeraRepository
import com.wateera.app.domain.ConflictDetector
import com.wateera.app.domain.DomainCalculators
import com.wateera.app.domain.StreakAndAnalyticsEngine
import com.wateera.app.domain.TimeSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HabitWithStats(
    val habit: HabitEntity,
    val doneToday: Boolean,
    val currentStreak: Int
)

data class WateeraUiState(
    val prefs: UserPrefs = UserPrefs(),
    val tasks: List<TaskEntity> = emptyList(),
    val deletedTasks: List<TaskEntity> = emptyList(),
    val habitsWithStats: List<HabitWithStats> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val transactions: List<FinanceTransactionEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedTimeRange: Int = 0,
    val selectedCalendarDayOffset: Int = 0,
    val lastDeletedTaskId: String? = null,
    val weeklyTaskSeries: List<Float> = listOf(0.3f, 0.4f, 0.5f, 0.6f, 0.55f, 0.8f, 0.7f),
    val weeklyHabitSeries: List<Float> = listOf(0.25f, 0.35f, 0.45f, 0.4f, 0.5f, 0.6f, 0.55f),
    val conflictingEventIds: Set<String> = emptySet()
) {
    val todayEpochDay: Long get() = LocalDate.now().toEpochDay()
    val completedTasksCount: Int get() = tasks.count { it.isCompleted }
    val completedHabitsTodayCount: Int get() = habitsWithStats.count { it.doneToday }
    val totalDailyItems: Int get() = tasks.size + habitsWithStats.size
    val onTrackDailyItems: Int get() = completedTasksCount + completedHabitsTodayCount
    val taskCompletionPercent: Int get() = DomainCalculators.completionPercent(completedTasksCount, tasks.size)
    val bestActiveStreak: Int get() = habitsWithStats.maxOfOrNull { it.currentStreak } ?: 0
    val netFinanceMinorUnits: Long
        get() = transactions.sumOf { if (it.isIncome) it.amountMinorUnits else -it.amountMinorUnits }

    val filteredTasks: List<TaskEntity>
        get() = if (searchQuery.isBlank()) tasks else tasks.filter {
            it.title.contains(searchQuery, true) || it.lifeArea.contains(searchQuery, true) || it.notes.contains(searchQuery, true)
        }

    val globalSearchCount: Int
        get() {
            if (searchQuery.isBlank()) return 0
            val q = searchQuery
            return filteredTasks.size +
                notes.count { it.title.contains(q, true) || it.content.contains(q, true) } +
                resources.count { it.title.contains(q, true) || it.url.contains(q, true) } +
                habitsWithStats.count { it.habit.title.contains(q, true) }
        }

    val selectedDayEpoch: Long get() = todayEpochDay + selectedCalendarDayOffset
    val eventsForSelectedDay: List<CalendarEventEntity>
        get() = events.filter { it.epochDay == selectedDayEpoch }
}

@HiltViewModel
class WateeraViewModel @Inject constructor(
    private val repository: WateeraRepository,
    private val prefsStore: UserPreferencesStore
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTimeRange = MutableStateFlow(0)
    private val selectedDayOffset = MutableStateFlow(0)
    private val lastDeletedTaskId = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repository.observeTasks(),
        repository.observeDeletedTasks(),
        repository.observeHabits(),
        repository.observeHabitLogs(),
        repository.observeEvents()
    ) { tasks, deleted, habits, logs, events ->
        CoreBundle(tasks, deleted, habits, logs, events)
    }

    private val hubDataFlow = combine(
        repository.observeProjects(),
        repository.observeGoals(),
        repository.observeRoutines(),
        repository.observeNotes(),
        repository.observeResources(),
        repository.observeTransactions()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        HubBundle(
            projects = arr[0] as List<ProjectEntity>,
            goals = arr[1] as List<GoalEntity>,
            routines = arr[2] as List<RoutineEntity>,
            notes = arr[3] as List<NoteEntity>,
            resources = arr[4] as List<ResourceEntity>,
            transactions = arr[5] as List<FinanceTransactionEntity>
        )
    }

    val uiState: StateFlow<WateeraUiState> = combine(
        prefsStore.prefsFlow,
        coreDataFlow,
        hubDataFlow,
        searchQuery,
        selectedTimeRange,
        selectedDayOffset,
        lastDeletedTaskId
    ) { arr ->
        val prefs = arr[0] as UserPrefs
        val core = arr[1] as CoreBundle
        val hub = arr[2] as HubBundle
        val today = LocalDate.now().toEpochDay()

        val logsByHabit = core.habitLogs.groupBy { it.habitId }
        val habitsWithStats = core.habits.map { h ->
            val days = logsByHabit[h.id].orEmpty().map { it.epochDay }.toSet()
            HabitWithStats(
                habit = h,
                doneToday = days.contains(today),
                currentStreak = StreakAndAnalyticsEngine.computeCurrentStreak(days, today)
            )
        }

        val taskCountsByDay = core.tasks.mapNotNull { it.completedEpochDay }.groupingBy { it }.eachCount()
        val habitCountsByDay = core.habitLogs.groupingBy { it.epochDay }.eachCount()

        val slots = core.events.map { e ->
            val startMin = e.startHour * 60
            TimeSlot(e.id, e.epochDay, startMin, startMin + e.durationMinutes)
        }

        WateeraUiState(
            prefs = prefs,
            tasks = core.tasks,
            deletedTasks = core.deletedTasks,
            habitsWithStats = habitsWithStats,
            events = core.events,
            projects = hub.projects,
            goals = hub.goals,
            routines = hub.routines,
            notes = hub.notes,
            resources = hub.resources,
            transactions = hub.transactions,
            searchQuery = arr[3] as String,
            selectedTimeRange = arr[4] as Int,
            selectedCalendarDayOffset = arr[5] as Int,
            lastDeletedTaskId = arr[6] as String?,
            weeklyTaskSeries = StreakAndAnalyticsEngine.lastSevenDaysSeries(taskCountsByDay, today, core.tasks.size),
            weeklyHabitSeries = StreakAndAnalyticsEngine.lastSevenDaysSeries(habitCountsByDay, today, core.habits.size),
            conflictingEventIds = ConflictDetector.findOverlappingIds(slots)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WateeraUiState())

    private data class CoreBundle(
        val tasks: List<TaskEntity>,
        val deletedTasks: List<TaskEntity>,
        val habits: List<HabitEntity>,
        val habitLogs: List<HabitLogEntity>,
        val events: List<CalendarEventEntity>
    )

    private data class HubBundle(
        val projects: List<ProjectEntity>,
        val goals: List<GoalEntity>,
        val routines: List<RoutineEntity>,
        val notes: List<NoteEntity>,
        val resources: List<ResourceEntity>,
        val transactions: List<FinanceTransactionEntity>
    )

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    init {
        viewModelScope.launch { repository.ensureStarterDataIfEmpty() }
        viewModelScope.launch {
            val prefs = prefsStore.prefsFlow.first()
            if (prefs.autoCheckUpdates) checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value is UpdateCheckState.Checking) return
        viewModelScope.launch {
            _updateState.value = UpdateCheckState.Checking
            val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            _updateState.value = if (!manual && result is UpdateCheckState.Error) UpdateCheckState.Idle else result
        }
    }

    fun downloadAndInstallUpdate(context: android.content.Context, downloadUrl: String, fallbackUrl: String) {
        viewModelScope.launch {
            _downloadProgress.value = 0f
            val res = AppUpdateChecker.downloadApk(context, downloadUrl) { _downloadProgress.value = it }
            _downloadProgress.value = null
            res.onSuccess { file ->
                runCatching { context.startActivity(AppUpdateChecker.installApkIntent(context, file)) }
                    .onFailure { runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) } }
            }.onFailure {
                runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateCheckState.Idle
        _downloadProgress.value = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoCheckUpdates(enabled) }

    fun observeTask(id: String): Flow<TaskEntity?> = repository.observeTask(id)
    fun observeSubtasks(id: String): Flow<List<SubtaskEntity>> = repository.observeSubtasks(id)

    fun updateSearch(q: String) { searchQuery.value = q }
    fun selectTimeRange(idx: Int) { selectedTimeRange.value = idx }
    fun selectCalendarDayOffset(offset: Int) { selectedDayOffset.value = offset }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch { repository.toggleTaskWithRecurrence(task) }
    fun toggleTaskFavorite(task: TaskEntity) = viewModelScope.launch { repository.toggleTaskFavorite(task.id, task.isFavorite) }
    fun toggleSubtask(sub: SubtaskEntity) = viewModelScope.launch { repository.toggleSubtask(sub.id, sub.isCompleted) }
    fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int) =
        viewModelScope.launch { repository.addSubtask(taskId, title, subtitle, toneIndex) }

    fun softDeleteTask(taskId: String) = viewModelScope.launch {
        repository.softDeleteTask(taskId)
        lastDeletedTaskId.value = taskId
    }

    fun undoLastDelete() = viewModelScope.launch {
        lastDeletedTaskId.value?.let { repository.restoreTask(it); lastDeletedTaskId.value = null }
    }

    fun clearLastDeleteBanner() { lastDeletedTaskId.value = null }
    fun restoreTask(taskId: String) = viewModelScope.launch { repository.restoreTask(taskId) }
    fun purgeTask(taskId: String) = viewModelScope.launch { repository.purgeTask(taskId) }

    fun toggleHabitToday(habitId: String) = viewModelScope.launch { repository.toggleHabitLogToday(habitId) }
    fun advanceProject(project: ProjectEntity) = viewModelScope.launch { repository.advanceProject(project) }
    fun incrementGoal(goal: GoalEntity) = viewModelScope.launch { repository.incrementGoal(goal) }
    fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int) = viewModelScope.launch { repository.toggleRoutineStep(routine, stepIndex) }
    fun resetRoutine(routine: RoutineEntity) = viewModelScope.launch { repository.resetRoutine(routine) }
    fun cycleResourceStatus(resource: ResourceEntity) = viewModelScope.launch { repository.cycleResourceStatus(resource) }

    fun addFinanceEntry(title: String, minorUnits: Long, isIncome: Boolean, category: String) =
        viewModelScope.launch {
            if (title.isNotBlank() && minorUnits > 0L) repository.saveTransaction(title, minorUnits, isIncome, category)
        }

    fun saveQuickCapture(
        title: String,
        moduleType: String,
        priority: String,
        recurrenceRule: String,
        notes: String
    ) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val today = LocalDate.now().toEpochDay()
        when (moduleType) {
            ItemModuleType.HABIT.name -> repository.saveHabit(HabitEntity(title = title.trim(), category = priority, toneIndex = (0..2).random()))
            ItemModuleType.EVENT.name -> repository.saveEvent(
                CalendarEventEntity(
                    title = title.trim(),
                    moduleLabel = priority,
                    location = notes.ifBlank { "Local" },
                    epochDay = today,
                    startHour = 11,
                    timeDisplay = "11:00 · ${notes.ifBlank { "Local" }}",
                    toneIndex = (0..2).random()
                )
            )
            ItemModuleType.NOTE.name -> repository.saveNote(title, notes.ifBlank { title })
            ItemModuleType.PROJECT.name -> repository.saveProject(title, notes)
            ItemModuleType.GOAL.name -> repository.saveGoal(title)
            ItemModuleType.ROUTINE.name -> repository.saveRoutine(title, notes)
            ItemModuleType.RESOURCE.name -> repository.saveResource(title, notes)
            else -> repository.saveTask(
                TaskEntity(
                    title = title.trim(),
                    priority = priority,
                    recurrenceRule = recurrenceRule,
                    notes = notes.trim(),
                    dueEpochDay = today
                )
            )
        }
    }

    fun updateExistingTask(existing: TaskEntity, title: String, priority: String, recurrenceRule: String, location: String, notes: String) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            repository.saveTask(
                existing.copy(
                    title = title.trim(),
                    priority = priority,
                    recurrenceRule = recurrenceRule,
                    locationLabel = location.trim(),
                    notes = notes.trim()
                )
            )
        }


    fun updateNote(note: NoteEntity, title: String, content: String) =
        viewModelScope.launch { repository.updateNote(note, title, content) }
    fun exportFinanceCsv(onReady: (String) -> Unit) =
        viewModelScope.launch { onReady(repository.exportFinanceCsv()) }
    fun completeOnboarding() = viewModelScope.launch { prefsStore.completeOnboarding() }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch { onReady(repository.exportBackupJson()) }
    fun setUserName(name: String) = viewModelScope.launch { prefsStore.setUserName(name) }
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage() }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
}
