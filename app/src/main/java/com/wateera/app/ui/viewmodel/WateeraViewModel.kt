package com.wateera.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.BuildConfig
import com.wateera.app.core.database.*
import com.wateera.app.core.datastore.UserPreferencesStore
import com.wateera.app.core.datastore.UserPrefs
import com.wateera.app.core.update.AppUpdateChecker
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.core.util.DomainCalculators
import com.wateera.app.data.repository.WateeraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class WateeraUiState(
    val prefs: UserPrefs = UserPrefs(),
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val transactions: List<FinanceTransactionEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedTimeRange: Int = 0,
    val selectedCalendarDayOffset: Int = 0,
    val lastDeletedTaskId: String? = null
) {
    val todayEpochDay: Long get() = LocalDate.now().toEpochDay()
    val completedTasksCount: Int get() = tasks.count { it.isCompleted }
    val completedHabitsTodayCount: Int get() = habits.count { it.completedTodayEpochDay == todayEpochDay }
    val totalDailyItems: Int get() = tasks.size + habits.size
    val onTrackDailyItems: Int get() = completedTasksCount + completedHabitsTodayCount
    val taskCompletionPercent: Int get() = DomainCalculators.completionPercent(completedTasksCount, tasks.size)
    val bestActiveStreak: Int get() = habits.maxOfOrNull { it.currentStreak } ?: 0
    val netFinanceMinorUnits: Long
        get() = transactions.sumOf { if (it.isIncome) it.amountMinorUnits else -it.amountMinorUnits }

    val filteredTasks: List<TaskEntity>
        get() = if (searchQuery.isBlank()) tasks else tasks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.lifeArea.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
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
    private val selectedCalendarDayOffset = MutableStateFlow(0)
    private val lastDeletedTaskId = MutableStateFlow<String?>(null)

    private val dataFlow = combine(
        repository.observeTasks(),
        repository.observeHabits(),
        repository.observeEvents(),
        repository.observeNotes(),
        repository.observeProjects(),
        repository.observeTransactions()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        DataBundle(
            tasks = arr[0] as List<TaskEntity>,
            habits = arr[1] as List<HabitEntity>,
            events = arr[2] as List<CalendarEventEntity>,
            notes = arr[3] as List<NoteEntity>,
            projects = arr[4] as List<ProjectEntity>,
            transactions = arr[5] as List<FinanceTransactionEntity>
        )
    }

    val uiState: StateFlow<WateeraUiState> = combine(
        prefsStore.prefsFlow,
        dataFlow,
        searchQuery,
        selectedTimeRange,
        selectedCalendarDayOffset,
        lastDeletedTaskId
    ) { arr ->
        val bundle = arr[1] as DataBundle
        WateeraUiState(
            prefs = arr[0] as UserPrefs,
            tasks = bundle.tasks,
            habits = bundle.habits,
            events = bundle.events,
            notes = bundle.notes,
            projects = bundle.projects,
            transactions = bundle.transactions,
            searchQuery = arr[2] as String,
            selectedTimeRange = arr[3] as Int,
            selectedCalendarDayOffset = arr[4] as Int,
            lastDeletedTaskId = arr[5] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WateeraUiState())

    private data class DataBundle(
        val tasks: List<TaskEntity>,
        val habits: List<HabitEntity>,
        val events: List<CalendarEventEntity>,
        val notes: List<NoteEntity>,
        val projects: List<ProjectEntity>,
        val transactions: List<FinanceTransactionEntity>
    )

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    init {
        viewModelScope.launch { repository.ensureStarterTemplatesIfEmpty() }
        viewModelScope.launch {
            val prefs = prefsStore.prefsFlow.first()
            if (prefs.autoCheckUpdates) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value is UpdateCheckState.Checking) return
        viewModelScope.launch {
            _updateState.value = UpdateCheckState.Checking
            val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            _updateState.value = if (!manual && result is UpdateCheckState.Error) {
                UpdateCheckState.Idle
            } else {
                result
            }
        }
    }

    fun downloadAndInstallUpdate(
        context: android.content.Context,
        downloadUrl: String,
        fallbackUrl: String
    ) {
        viewModelScope.launch {
            _downloadProgress.value = 0f
            val res = AppUpdateChecker.downloadApk(context, downloadUrl) { p ->
                _downloadProgress.value = p
            }
            _downloadProgress.value = null
            res.onSuccess { file ->
                runCatching {
                    context.startActivity(AppUpdateChecker.installApkIntent(context, file))
                }.onFailure {
                    runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) }
                }
            }.onFailure {
                runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateCheckState.Idle
        _downloadProgress.value = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setAutoCheckUpdates(enabled)
    }

    fun observeTask(taskId: String): Flow<TaskEntity?> = repository.observeTask(taskId)
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = repository.observeSubtasks(taskId)

    fun updateSearch(query: String) { searchQuery.value = query }
    fun selectTimeRange(index: Int) { selectedTimeRange.value = index }
    fun selectCalendarDayOffset(offset: Int) { selectedCalendarDayOffset.value = offset }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch {
        repository.toggleTask(task.id, task.isCompleted)
    }

    fun toggleTaskFavorite(task: TaskEntity) = viewModelScope.launch {
        repository.toggleTaskFavorite(task.id, task.isFavorite)
    }

    fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int) = viewModelScope.launch {
        repository.addSubtask(taskId, title, subtitle, toneIndex)
    }

    fun softDeleteTask(taskId: String) = viewModelScope.launch {
        repository.softDeleteTask(taskId)
        lastDeletedTaskId.value = taskId
    }

    fun undoLastDelete() = viewModelScope.launch {
        lastDeletedTaskId.value?.let { id ->
            repository.restoreTask(id)
            lastDeletedTaskId.value = null
        }
    }

    fun clearLastDeleteBanner() {
        lastDeletedTaskId.value = null
    }

    fun toggleSubtask(subtask: SubtaskEntity) = viewModelScope.launch {
        repository.toggleSubtask(subtask.id, subtask.isCompleted)
    }

    fun toggleHabit(habit: HabitEntity) = viewModelScope.launch {
        repository.toggleHabitToday(habit)
    }

    fun advanceProject(project: ProjectEntity) = viewModelScope.launch {
        repository.advanceProjectProgress(project)
    }

    fun addFinanceEntry(title: String, amountMinorUnits: Long, isIncome: Boolean, category: String) =
        viewModelScope.launch {
            if (title.isBlank() || amountMinorUnits <= 0L) return@launch
            repository.saveTransaction(title, amountMinorUnits, isIncome, category)
        }

    fun saveQuickCapture(
        title: String,
        moduleType: String,
        priority: String,
        notes: String
    ) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val today = LocalDate.now().toEpochDay()
        when (moduleType) {
            ItemModuleType.HABIT.name -> repository.saveHabit(
                HabitEntity(title = title.trim(), category = priority, toneIndex = (0..2).random())
            )
            ItemModuleType.EVENT.name -> repository.saveEvent(
                CalendarEventEntity(
                    title = title.trim(),
                    moduleLabel = priority,
                    location = notes.ifBlank { "Local" },
                    epochDay = today,
                    startHour = 10,
                    timeDisplay = "10:00 · ${notes.ifBlank { "Local" }}",
                    toneIndex = (0..2).random()
                )
            )
            ItemModuleType.NOTE.name -> repository.saveNote(
                title = title.trim(),
                content = notes.ifBlank { title.trim() }
            )
            ItemModuleType.PROJECT.name -> repository.saveProject(
                name = title.trim(),
                description = notes.trim()
            )
            else -> repository.saveTask(
                TaskEntity(
                    title = title.trim(),
                    moduleType = moduleType,
                    priority = priority,
                    notes = notes.trim(),
                    dueEpochDay = today
                )
            )
        }
    }

    fun updateExistingTask(
        existing: TaskEntity,
        title: String,
        priority: String,
        location: String,
        notes: String
    ) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repository.saveTask(
            existing.copy(
                title = title.trim(),
                priority = priority,
                locationLabel = location.trim(),
                notes = notes.trim()
            )
        )
    }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(repository.exportBackupJson())
    }

    fun setUserName(name: String) = viewModelScope.launch { prefsStore.setUserName(name) }
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage() }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
}
