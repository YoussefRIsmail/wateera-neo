package com.wateera.app.domain.repository

import com.wateera.app.data.local.*
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeActive(): Flow<List<TaskEntity>>
    fun observeArchived(): Flow<List<TaskEntity>>
    fun observeDeleted(): Flow<List<TaskEntity>>
    fun observeById(id: String): Flow<TaskEntity?>
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>>
    suspend fun save(task: TaskEntity)
    suspend fun toggleCompleteWithRecurrence(task: TaskEntity)
    suspend fun cycleStatus(task: TaskEntity)
    suspend fun duplicate(task: TaskEntity)
    suspend fun rescheduleToTomorrow(taskId: String)
    suspend fun toggleFavorite(taskId: String, current: Boolean)
    suspend fun archive(taskId: String)
    suspend fun softDelete(taskId: String)
    suspend fun restore(taskId: String)
    suspend fun purge(taskId: String)
    suspend fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int)
    suspend fun toggleSubtask(subtaskId: String, current: Boolean)
    suspend fun deleteSubtask(subtaskId: String)
    suspend fun seedStarterIfEmpty(isArabic: Boolean = true)
    suspend fun carryOverUnfinishedTodayToTomorrow(): Int
}

interface HabitRepository {
    fun observeHabits(): Flow<List<HabitEntity>>
    fun observeLogs(): Flow<List<HabitLogEntity>>
    suspend fun saveHabit(habit: HabitEntity)
    suspend fun toggleToday(habitId: String)
    suspend fun toggleOnDate(habitId: String, epochDay: Long)
    suspend fun deleteHabit(habitId: String)
}

interface CalendarRepository {
    fun observeEvents(): Flow<List<CalendarEventEntity>>
    suspend fun saveEvent(event: CalendarEventEntity)
    suspend fun savePulledEvents(events: List<CalendarEventEntity>)
    suspend fun markLocalEventSyncedToGoogle(localEvent: CalendarEventEntity, googleRawId: String)
    suspend fun deleteEvent(eventId: String)
}

interface PlanningRepository {
    fun observeProjects(): Flow<List<ProjectEntity>>
    fun observeGoals(): Flow<List<GoalEntity>>
    fun observeRoutines(): Flow<List<RoutineEntity>>
    suspend fun saveProject(name: String, description: String, lifeArea: String)
    suspend fun updateProject(project: ProjectEntity, name: String, description: String, lifeArea: String, progressPercent: Int)
    suspend fun advanceProject(project: ProjectEntity)
    suspend fun deleteProject(id: String)
    suspend fun saveGoal(title: String, targetValue: Int, unit: String)
    suspend fun updateGoal(goal: GoalEntity, title: String, targetValue: Int, unit: String, lifeArea: String)
    suspend fun adjustGoal(goal: GoalEntity, delta: Int)
    suspend fun deleteGoal(id: String)
    suspend fun saveRoutine(title: String, stepsPipeSeparated: String, scheduleHint: String = "Daily")
    suspend fun updateRoutine(routine: RoutineEntity, title: String, stepsPipeSeparated: String, scheduleHint: String)
    suspend fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int)
    suspend fun resetRoutine(routine: RoutineEntity)
    suspend fun deleteRoutine(id: String)
}

interface KnowledgeRepository {
    fun observeNotes(): Flow<List<NoteEntity>>
    fun observeResources(): Flow<List<ResourceEntity>>
    suspend fun saveNote(title: String, content: String, lifeArea: String)
    suspend fun updateNote(existing: NoteEntity, title: String, content: String)
    suspend fun togglePinNote(existing: NoteEntity)
    suspend fun deleteNote(id: String)
    suspend fun saveResource(title: String, url: String, type: String = "ARTICLE")
    suspend fun cycleResourceStatus(resource: ResourceEntity)
    suspend fun deleteResource(id: String)
}

interface FinanceRepository {
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>
    suspend fun saveTransaction(title: String, minorUnits: Long, isIncome: Boolean, category: String)
    suspend fun deleteTransaction(id: String)
    suspend fun exportCsv(): String
}

interface BackupSyncRepository {
    fun observePendingSyncCount(): Flow<Int>
    suspend fun exportFullBackupJson(): String
    suspend fun restoreFromBackupJson(jsonText: String): Boolean
    suspend fun markQueueSynced()
}
