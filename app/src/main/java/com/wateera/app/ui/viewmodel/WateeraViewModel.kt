package com.wateera.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.database.*
import com.wateera.app.core.datastore.UserPreferencesStore
import com.wateera.app.core.datastore.UserPrefs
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
    val searchQuery: String = "",
    val selectedTimeRange: Int = 0 // 0=Week, 1=Month, 2=Year
) {
    val todayEpochDay: Long get() = LocalDate.now().toEpochDay()
    val completedTasksCount: Int get() = tasks.count { it.isCompleted }
    val completedHabitsTodayCount: Int get() = habits.count { it.completedTodayEpochDay == todayEpochDay }
    val totalDailyItems: Int get() = tasks.size + habits.size
    val onTrackDailyItems: Int get() = completedTasksCount + completedHabitsTodayCount
    val taskCompletionPercent: Int get() = DomainCalculators.completionPercent(completedTasksCount, tasks.size)
    val bestActiveStreak: Int get() = habits.maxOfOrNull { it.currentStreak } ?: 0

    val filteredTasks: List<TaskEntity>
        get() = if (searchQuery.isBlank()) tasks else tasks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.lifeArea.contains(searchQuery, ignoreCase = true)
        }
}

@HiltViewModel
class WateeraViewModel @Inject constructor(
    private val repository: WateeraRepository,
    private val prefsStore: UserPreferencesStore
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTimeRange = MutableStateFlow(0)

    val uiState: StateFlow<WateeraUiState> = combine(
        prefsStore.prefsFlow,
        repository.observeTasks(),
        repository.observeHabits(),
        repository.observeEvents(),
        searchQuery,
        selectedTimeRange
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        WateeraUiState(
            prefs = values[0] as UserPrefs,
            tasks = values[1] as List<TaskEntity>,
            habits = values[2] as List<HabitEntity>,
            events = values[3] as List<CalendarEventEntity>,
            searchQuery = values[4] as String,
            selectedTimeRange = values[5] as Int
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WateeraUiState())

    init {
        viewModelScope.launch {
            repository.ensureStarterTemplatesIfEmpty()
        }
    }

    fun observeTask(taskId: String): Flow<TaskEntity?> = repository.observeTask(taskId)
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = repository.observeSubtasks(taskId)

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun selectTimeRange(index: Int) {
        selectedTimeRange.value = index
    }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch {
        repository.toggleTask(task.id, task.isCompleted)
    }

    fun toggleTaskFavorite(task: TaskEntity) = viewModelScope.launch {
        repository.toggleTaskFavorite(task.id, task.isFavorite)
    }

    fun toggleSubtask(subtask: SubtaskEntity) = viewModelScope.launch {
        repository.toggleSubtask(subtask.id, subtask.isCompleted)
    }

    fun toggleHabit(habit: HabitEntity) = viewModelScope.launch {
        repository.toggleHabitToday(habit)
    }

    fun saveQuickCapture(
        title: String,
        moduleType: String,
        priority: String,
        notes: String,
        dueEpochDay: Long? = LocalDate.now().toEpochDay()
    ) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repository.saveTask(
            TaskEntity(
                title = title.trim(),
                moduleType = moduleType,
                priority = priority,
                notes = notes.trim(),
                dueEpochDay = dueEpochDay
            )
        )
    }

    fun updateExistingTask(existing: TaskEntity, title: String, priority: String, notes: String) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            repository.saveTask(
                existing.copy(
                    title = title.trim(),
                    priority = priority,
                    notes = notes.trim()
                )
            )
        }

    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage() }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
}
