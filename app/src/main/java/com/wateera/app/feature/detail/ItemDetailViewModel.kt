package com.wateera.app.feature.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.wateera.app.data.local.*
import com.wateera.app.data.work.WateeraReminderWorker
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit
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
    fun deleteSubtask(subId: String) = viewModelScope.launch { taskRepo.deleteSubtask(subId) }
    fun addSubtask(taskId: String, title: String, subtitle: String, tone: Int) = viewModelScope.launch {
        taskRepo.addSubtask(taskId, title, subtitle, tone)
    }
    fun duplicate(task: TaskEntity) = viewModelScope.launch { taskRepo.duplicate(task) }
    fun archive(taskId: String) = viewModelScope.launch { taskRepo.archive(taskId) }
    fun softDelete(taskId: String) = viewModelScope.launch { taskRepo.softDelete(taskId) }

    fun saveCapture(
        title: String,
        moduleType: String,
        lifeArea: String,
        priority: String,
        recurrence: String,
        notes: String
    ) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@launch
        val today = LocalDate.now().toEpochDay()
        when (moduleType) {
            ItemModuleType.HABIT.name -> habitRepo.saveHabit(
                HabitEntity(title = cleanTitle, category = lifeArea)
            )
            ItemModuleType.EVENT.name -> calendarRepo.saveEvent(
                CalendarEventEntity(
                    title = cleanTitle,
                    moduleLabel = lifeArea,
                    location = notes.ifBlank { lifeArea },
                    epochDay = today,
                    startHour = 10,
                    durationMinutes = 60,
                    timeDisplay = "10:00 AM"
                )
            )
            ItemModuleType.PROJECT.name -> planningRepo.saveProject(cleanTitle, notes.trim(), lifeArea)
            ItemModuleType.GOAL.name -> planningRepo.saveGoal(cleanTitle, 100, "%")
            ItemModuleType.ROUTINE.name -> planningRepo.saveRoutine(cleanTitle, notes.ifBlank { cleanTitle })
            ItemModuleType.NOTE.name -> knowledgeRepo.saveNote(cleanTitle, notes.ifBlank { cleanTitle }, lifeArea)
            ItemModuleType.RESOURCE.name -> knowledgeRepo.saveResource(cleanTitle, notes.trim().ifBlank { cleanTitle })
            else -> taskRepo.save(
                TaskEntity(
                    title = cleanTitle,
                    lifeArea = lifeArea,
                    priority = priority,
                    recurrenceRule = recurrence,
                    notes = notes.trim(),
                    dueEpochDay = today
                )
            )
        }
    }

    fun updateTask(
        existing: TaskEntity,
        title: String,
        priority: String,
        recurrence: String,
        lifeArea: String,
        location: String,
        notes: String,
        dueDateIso: String = ""
    ) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@launch
        val parsedDueDay = dueDateIso.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }
            ?: existing.dueEpochDay
        taskRepo.save(
            existing.copy(
                title = cleanTitle,
                priority = priority,
                recurrenceRule = recurrence,
                lifeArea = lifeArea,
                locationLabel = location.trim(),
                notes = notes.trim(),
                dueEpochDay = parsedDueDay,
                updatedAtUtc = System.currentTimeMillis(),
                revision = existing.revision + 1
            )
        )
    }

    fun scheduleReminderIn30m(context: Context, task: TaskEntity) {
        val data = Data.Builder().putString("title", task.title).putString("body", "${task.lifeArea} · ${task.priority}").build()
        val req = OneTimeWorkRequestBuilder<WateeraReminderWorker>().setInitialDelay(30, TimeUnit.MINUTES).setInputData(data).build()
        WorkManager.getInstance(context).enqueue(req)
    }
}
