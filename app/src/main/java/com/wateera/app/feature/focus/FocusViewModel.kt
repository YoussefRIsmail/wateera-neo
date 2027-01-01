package com.wateera.app.feature.focus

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.focus.FocusSessionManager
import com.wateera.app.core.focus.FocusSessionState
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.*
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class TaskViewFilter { INBOX, TODAY, UPCOMING, OVERDUE, COMPLETED, ALL }

@Immutable
data class FocusUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val filteredTasks: List<TaskEntity> = emptyList(),
    val taskFilter: TaskViewFilter = TaskViewFilter.TODAY,
    val selectedArea: String = "ALL",
    val routines: List<RoutineEntity> = emptyList(),
    val focusSession: FocusSessionState = FocusSessionState()
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val taskRepo: TaskRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository,
    private val focusManager: FocusSessionManager,
    private val trashCoordinator: TrashUndoCoordinator
) : ViewModel() {
    private val _filter = MutableStateFlow(TaskViewFilter.TODAY)
    private val _area = MutableStateFlow("ALL")

    val uiState: StateFlow<FocusUiState> = combine(
        taskRepo.observeActive(),
        planningRepo.observeRoutines(),
        combine(_filter, _area) { f, a -> f to a },
        focusManager.state
    ) { tasks, routines, (filter, area), session ->
        val today = LocalDate.now().toEpochDay()
        val areaFiltered = tasks.filter { area == "ALL" || it.lifeArea.equals(area, ignoreCase = true) }
        val filtered = when (filter) {
            TaskViewFilter.INBOX -> areaFiltered.filter { !it.isCompleted && it.status == ItemStatus.INBOX.name }
            TaskViewFilter.TODAY -> areaFiltered.filter { !it.isCompleted && (it.dueEpochDay == null || it.dueEpochDay == today) }
            TaskViewFilter.UPCOMING -> areaFiltered.filter { !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay > today }
            TaskViewFilter.OVERDUE -> areaFiltered.filter { !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay < today }
            TaskViewFilter.COMPLETED -> areaFiltered.filter { it.isCompleted }
            TaskViewFilter.ALL -> areaFiltered
        }
        FocusUiState(tasks, filtered, filter, area, routines, session)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    fun selectFilter(f: TaskViewFilter) { _filter.value = f }
    fun selectArea(a: String) { _area.value = a }

    fun setFocusPreset(minutes: Int) = focusManager.setPreset(minutes)
    fun toggleFocusTimer() = focusManager.toggleStartPause()
    fun resetFocusTimer() = focusManager.reset()
    fun startFocusOnTask(task: TaskEntity) = focusManager.startForTask(task.id, task.title, focusManager.state.value.presetMinutes)
    fun unlinkFocusTask() = focusManager.unlinkTask()
    fun completeLinkedTask() = viewModelScope.launch {
        val linkedId = focusManager.state.value.linkedTaskId ?: return@launch
        val t = uiState.value.tasks.firstOrNull { it.id == linkedId }
        if (t != null && !t.isCompleted) {
            taskRepo.toggleCompleteWithRecurrence(t)
            WateeraAlarmScheduler.cancelTaskAlarm(appContext, t.id)
            WateeraWidgetProvider.requestUpdate(appContext)
        }
        focusManager.unlinkTask()
    }

    fun quickAddTask(title: String, projectId: String? = null) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val today = LocalDate.now().toEpochDay()
        val isInbox = _filter.value == TaskViewFilter.INBOX
        taskRepo.save(
            TaskEntity(
                title = title.trim(),
                lifeArea = if (_area.value == "ALL") "Work" else _area.value,
                projectId = projectId,
                status = if (isInbox) ItemStatus.INBOX.name else ItemStatus.NEXT.name,
                dueEpochDay = if (isInbox) null else today
            )
        )
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch {
        taskRepo.toggleCompleteWithRecurrence(task)
        if (!task.isCompleted) WateeraAlarmScheduler.cancelTaskAlarm(appContext, task.id)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun snoozeTaskToTomorrow(task: TaskEntity) = viewModelScope.launch {
        taskRepo.rescheduleToTomorrow(task.id)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun deleteTask(task: TaskEntity) = viewModelScope.launch {
        taskRepo.softDelete(task.id)
        WateeraAlarmScheduler.cancelTaskAlarm(appContext, task.id)
        trashCoordinator.notifyDeleted("TASK", task.id, task.title, task.lifeArea)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun cycleTaskStatus(task: TaskEntity) = viewModelScope.launch { taskRepo.cycleStatus(task) }
    fun duplicateTask(task: TaskEntity) = viewModelScope.launch { taskRepo.duplicate(task) }
    fun convertTaskToNote(task: TaskEntity) = viewModelScope.launch {
        knowledgeRepo.saveNote(task.title, task.notes.ifBlank { task.title }, task.lifeArea)
        taskRepo.archive(task.id)
    }
    fun convertTaskToProject(task: TaskEntity) = viewModelScope.launch {
        planningRepo.saveProject(task.title, task.notes, task.lifeArea)
        taskRepo.archive(task.id)
    }

    fun addRoutine(title: String, steps: String, scheduleHint: String = "Daily") = viewModelScope.launch {
        planningRepo.saveRoutine(title, steps, scheduleHint)
    }
    fun updateRoutine(routine: RoutineEntity, title: String, steps: String, scheduleHint: String) = viewModelScope.launch {
        planningRepo.updateRoutine(routine, title, steps, scheduleHint)
    }
    fun toggleRoutineStep(r: RoutineEntity, idx: Int) = viewModelScope.launch { planningRepo.toggleRoutineStep(r, idx) }
    fun resetRoutine(r: RoutineEntity) = viewModelScope.launch { planningRepo.resetRoutine(r) }
    fun deleteRoutine(routine: RoutineEntity) = viewModelScope.launch {
        planningRepo.deleteRoutine(routine.id)
        trashCoordinator.notifyDeleted("ROUTINE", routine.id, routine.title, routine.scheduleHint)
    }
}
