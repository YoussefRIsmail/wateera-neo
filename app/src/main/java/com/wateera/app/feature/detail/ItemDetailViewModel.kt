package com.wateera.app.feature.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.wateera.app.core.focus.FocusSessionManager
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.*
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.data.work.WateeraReminderWorker
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val calendarRepo: CalendarRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository,
    private val focusManager: FocusSessionManager,
    private val trashCoordinator: TrashUndoCoordinator
) : ViewModel() {
    val projects: StateFlow<List<ProjectEntity>> = planningRepo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeTask(id: String): Flow<TaskEntity?> = taskRepo.observeById(id)
    fun observeSubtasks(id: String): Flow<List<SubtaskEntity>> = taskRepo.observeSubtasks(id)

    fun toggleFavorite(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleFavorite(task.id, task.isFavorite) }
    fun toggleSubtask(sub: SubtaskEntity) = viewModelScope.launch { taskRepo.toggleSubtask(sub.id, sub.isCompleted) }
    fun deleteSubtask(subId: String) = viewModelScope.launch { taskRepo.deleteSubtask(subId) }
    fun addSubtask(taskId: String, title: String, subtitle: String, tone: Int) = viewModelScope.launch {
        taskRepo.addSubtask(taskId, title, subtitle, tone)
    }
    fun duplicate(task: TaskEntity) = viewModelScope.launch { taskRepo.duplicate(task) }
    fun archive(taskId: String) = viewModelScope.launch {
        taskRepo.archive(taskId)
        WateeraAlarmScheduler.cancelTaskAlarm(appContext, taskId)
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun softDelete(task: TaskEntity) = viewModelScope.launch {
        taskRepo.softDelete(task.id)
        WateeraAlarmScheduler.cancelTaskAlarm(appContext, task.id)
        trashCoordinator.notifyDeleted("TASK", task.id, task.title, task.lifeArea)
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun softDelete(taskId: String) = viewModelScope.launch {
        taskRepo.softDelete(taskId)
        WateeraAlarmScheduler.cancelTaskAlarm(appContext, taskId)
        trashCoordinator.notifyDeleted("TASK", taskId, "")
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun startFocusForTask(task: TaskEntity) {
        focusManager.startForTask(task.id, task.title, 25)
    }

    fun saveCapture(
        title: String,
        moduleType: String,
        lifeArea: String,
        priority: String,
        recurrence: String,
        notes: String,
        dueEpochDay: Long? = null,
        dueTimeLabel: String = "",
        reminderLabel: String = "AT_TIME"
    ) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@launch
        val today = dueEpochDay ?: LocalDate.now().toEpochDay()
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
                    startHour = WateeraAlarmScheduler.parseLocalTime(dueTimeLabel)?.hour ?: 10,
                    durationMinutes = 60,
                    timeDisplay = dueTimeLabel.ifBlank { "10:00 AM" }
                )
            )
            ItemModuleType.PROJECT.name -> planningRepo.saveProject(cleanTitle, notes.trim(), lifeArea)
            ItemModuleType.GOAL.name -> planningRepo.saveGoal(cleanTitle, 100, "%")
            ItemModuleType.ROUTINE.name -> planningRepo.saveRoutine(cleanTitle, notes.ifBlank { cleanTitle })
            ItemModuleType.NOTE.name -> knowledgeRepo.saveNote(cleanTitle, notes.ifBlank { cleanTitle }, lifeArea)
            ItemModuleType.RESOURCE.name -> knowledgeRepo.saveResource(cleanTitle, notes.trim().ifBlank { cleanTitle })
            else -> {
                val created = TaskEntity(
                    title = cleanTitle,
                    lifeArea = lifeArea,
                    priority = priority,
                    recurrenceRule = recurrence,
                    notes = notes.trim(),
                    dueEpochDay = today,
                    dueTimeLabel = dueTimeLabel.trim(),
                    reminderLabel = reminderLabel
                )
                taskRepo.save(created)
                WateeraAlarmScheduler.scheduleTaskAlarm(appContext, created)
            }
        }
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun updateTask(
        existing: TaskEntity,
        title: String,
        priority: String,
        recurrence: String,
        lifeArea: String,
        location: String,
        notes: String,
        dueEpochDay: Long? = existing.dueEpochDay,
        dueTimeLabel: String = existing.dueTimeLabel,
        projectId: String? = existing.projectId,
        reminderLabel: String = existing.reminderLabel
    ) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@launch
        val updated = existing.copy(
            title = cleanTitle,
            priority = priority,
            recurrenceRule = recurrence,
            lifeArea = lifeArea,
            locationLabel = location.trim(),
            notes = notes.trim(),
            dueEpochDay = dueEpochDay,
            dueTimeLabel = dueTimeLabel.trim(),
            projectId = projectId,
            reminderLabel = reminderLabel,
            updatedAtUtc = System.currentTimeMillis(),
            revision = existing.revision + 1
        )
        taskRepo.save(updated)
        WateeraAlarmScheduler.scheduleTaskAlarm(appContext, updated)
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun scheduleReminderIn30m(context: Context, task: TaskEntity) {
        val data = Data.Builder()
            .putString(WateeraReminderWorker.KEY_TITLE, task.title)
            .putString(WateeraReminderWorker.KEY_BODY, "${task.lifeArea} · ${task.priority}")
            .build()
        val req = OneTimeWorkRequestBuilder<WateeraReminderWorker>().setInitialDelay(30, TimeUnit.MINUTES).setInputData(data).build()
        WorkManager.getInstance(context).enqueue(req)
    }
}
