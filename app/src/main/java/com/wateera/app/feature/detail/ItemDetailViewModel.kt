package com.wateera.app.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.*
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val calendarRepo: CalendarRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository
) : ViewModel() {

    fun observeTask(id: String): Flow<TaskEntity?> = taskRepo.observeById(id)
    fun observeSubtasks(id: String): Flow<List<SubtaskEntity>> = taskRepo.observeSubtasks(id)

    fun toggleFavorite(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleFavorite(task.id, task.isFavorite) }
    fun toggleSubtask(sub: SubtaskEntity) = viewModelScope.launch { taskRepo.toggleSubtask(sub.id, sub.isCompleted) }
    fun addSubtask(taskId: String, title: String, subtitle: String, tone: Int) = viewModelScope.launch { taskRepo.addSubtask(taskId, title, subtitle, tone) }
    fun archiveTask(taskId: String) = viewModelScope.launch { taskRepo.archive(taskId) }
    fun softDeleteTask(taskId: String) = viewModelScope.launch { taskRepo.softDelete(taskId) }

    fun updateTask(existing: TaskEntity, title: String, priority: String, recurrence: String, lifeArea: String, location: String, notes: String) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            taskRepo.save(existing.copy(title = title.trim(), priority = priority, recurrenceRule = recurrence, lifeArea = lifeArea, locationLabel = location.trim(), notes = notes.trim()))
        }

    fun saveCapture(title: String, moduleType: String, lifeArea: String, priority: String, recurrence: String, notes: String) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            val today = LocalDate.now().toEpochDay()
            when (moduleType) {
                ItemModuleType.HABIT.name -> habitRepo.saveHabit(HabitEntity(title = title.trim(), category = lifeArea, toneIndex = (0..2).random()))
                ItemModuleType.EVENT.name -> calendarRepo.saveEvent(CalendarEventEntity(title = title.trim(), moduleLabel = lifeArea, location = notes.ifBlank { "Local" }, epochDay = today, startHour = 11, timeDisplay = "11:00 · ${notes.ifBlank { "Local" }}", toneIndex = (0..2).random()))
                ItemModuleType.NOTE.name -> knowledgeRepo.saveNote(title, notes.ifBlank { title }, lifeArea)
                ItemModuleType.PROJECT.name -> planningRepo.saveProject(title, notes, lifeArea)
                ItemModuleType.GOAL.name -> planningRepo.saveGoal(title, 10, "steps")
                ItemModuleType.ROUTINE.name -> planningRepo.saveRoutine(title, notes)
                ItemModuleType.RESOURCE.name -> knowledgeRepo.saveResource(title, notes)
                else -> taskRepo.save(TaskEntity(title = title.trim(), lifeArea = lifeArea, priority = priority, recurrenceRule = recurrence, notes = notes.trim(), dueEpochDay = today))
            }
        }
}
