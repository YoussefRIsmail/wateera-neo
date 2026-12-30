package com.wateera.app.feature.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.*
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class TaskViewFilter { INBOX, TODAY, UPCOMING, OVERDUE, COMPLETED, ALL }

data class FocusUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val filteredTasks: List<TaskEntity> = emptyList(),
    val taskFilter: TaskViewFilter = TaskViewFilter.TODAY,
    val selectedArea: String = "ALL",
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList()
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository
) : ViewModel() {
    private val _filter = MutableStateFlow(TaskViewFilter.TODAY)
    private val _area = MutableStateFlow("ALL")

    val uiState: StateFlow<FocusUiState> = combine(
        taskRepo.observeActive(),
        planningRepo.observeProjects(),
        planningRepo.observeGoals(),
        planningRepo.observeRoutines(),
        combine(_filter, _area) { f, a -> f to a }
    ) { tasks, projects, goals, routines, (filter, area) ->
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
        FocusUiState(tasks, filtered, filter, area, projects, goals, routines)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    fun selectFilter(f: TaskViewFilter) { _filter.value = f }
    fun selectArea(a: String) { _area.value = a }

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
    }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleCompleteWithRecurrence(task) }
    fun cycleTaskStatus(task: TaskEntity) = viewModelScope.launch { taskRepo.cycleStatus(task) }
    fun duplicateTask(task: TaskEntity) = viewModelScope.launch { taskRepo.duplicate(task) }
    fun convertTaskToNote(task: TaskEntity) = viewModelScope.launch {
        knowledgeRepo.saveNote(task.title, task.notes.ifBlank { "Converted from task (${task.lifeArea})" }, task.lifeArea)
        taskRepo.archive(task.id)
    }
    fun convertTaskToProject(task: TaskEntity) = viewModelScope.launch {
        planningRepo.saveProject(task.title, task.notes, task.lifeArea)
        taskRepo.archive(task.id)
    }

    fun addProject(name: String, desc: String, area: String) = viewModelScope.launch { planningRepo.saveProject(name, desc, area) }
    fun advanceProject(p: ProjectEntity) = viewModelScope.launch { planningRepo.advanceProject(p) }
    fun deleteProject(id: String) = viewModelScope.launch { planningRepo.deleteProject(id) }

    fun addGoal(title: String, target: Int, unit: String) = viewModelScope.launch { planningRepo.saveGoal(title, target, unit) }
    fun adjustGoal(g: GoalEntity, delta: Int) = viewModelScope.launch { planningRepo.adjustGoal(g, delta) }
    fun deleteGoal(id: String) = viewModelScope.launch { planningRepo.deleteGoal(id) }

    fun addRoutine(title: String, steps: String) = viewModelScope.launch { planningRepo.saveRoutine(title, steps) }
    fun toggleRoutineStep(r: RoutineEntity, idx: Int) = viewModelScope.launch { planningRepo.toggleRoutineStep(r, idx) }
    fun resetRoutine(r: RoutineEntity) = viewModelScope.launch { planningRepo.resetRoutine(r) }
    fun deleteRoutine(id: String) = viewModelScope.launch { planningRepo.deleteRoutine(id) }
}
