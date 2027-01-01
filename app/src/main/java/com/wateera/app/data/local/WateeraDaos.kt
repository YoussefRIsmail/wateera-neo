package com.wateera.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NULL AND isArchived = 0 ORDER BY isCompleted ASC, updatedAtUtc DESC")
    fun observeActive(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NULL AND isArchived = 1 ORDER BY updatedAtUtc DESC")
    fun observeArchived(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeleted(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAtUtc IS NULL LIMIT 1")
    fun observeById(id: String): Flow<TaskEntity?>

    @Query("SELECT * FROM subtasks WHERE parentTaskId = :taskId")
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllSubtasks(): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(task: TaskEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(tasks: List<TaskEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertSubtask(subtask: SubtaskEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId")
    suspend fun deleteSubtask(subtaskId: String)

    @Query("UPDATE tasks SET isFavorite = :favorite, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun setFavorite(taskId: String, favorite: Boolean, now: Long)

    @Query("UPDATE tasks SET isArchived = :archived, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun setArchived(taskId: String, archived: Boolean, now: Long)

    @Query("UPDATE tasks SET status = :status, isCompleted = :completed, completedEpochDay = :completedDay, updatedAtUtc = :now, revision = revision + 1 WHERE id = :taskId")
    suspend fun updateStatus(taskId: String, status: String, completed: Boolean, completedDay: Long?, now: Long)

    @Query("UPDATE tasks SET dueEpochDay = :dueDay, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun updateDueDate(taskId: String, dueDay: Long, now: Long)

    @Query("UPDATE subtasks SET isCompleted = :completed WHERE id = :subtaskId")
    suspend fun setSubtaskCompleted(subtaskId: String, completed: Boolean)

    @Query("UPDATE tasks SET deletedAtUtc = :now, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun softDelete(taskId: String, now: Long)

    @Query("UPDATE tasks SET deletedAtUtc = NULL, isArchived = 0, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun restore(taskId: String, now: Long)

    @Query("DELETE FROM tasks WHERE id = :taskId") suspend fun purge(taskId: String)
    @Query("SELECT COUNT(*) FROM tasks") suspend fun countAll(): Int
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertHabit(habit: HabitEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertHabits(habits: List<HabitEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertLog(log: HabitLogEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertLogs(logs: List<HabitLogEntity>)
    @Query("UPDATE habits SET deletedAtUtc = :now WHERE id = :habitId") suspend fun softDeleteHabit(habitId: String, now: Long)
    @Query("UPDATE habits SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :habitId") suspend fun restoreHabit(habitId: String, now: Long)
    @Query("DELETE FROM habits WHERE id = :habitId") suspend fun purgeHabit(habitId: String)
    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay") suspend fun deleteLog(habitId: String, epochDay: Long)
    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay") suspend fun hasLog(habitId: String, epochDay: Long): Int
}

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendar_events WHERE deletedAtUtc IS NULL ORDER BY epochDay ASC, startHour ASC")
    fun observeEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events")
    suspend fun getAllIncludingDeleted(): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(event: CalendarEventEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(events: List<CalendarEventEntity>)
    @Query("UPDATE calendar_events SET deletedAtUtc = :now WHERE id = :eventId") suspend fun softDelete(eventId: String, now: Long)
    @Query("UPDATE calendar_events SET deletedAtUtc = NULL WHERE id = :eventId") suspend fun restore(eventId: String)
    @Query("DELETE FROM calendar_events WHERE id = :eventId") suspend fun purge(eventId: String)
}

@Dao
interface PlanningDao {
    @Query("SELECT * FROM projects WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>
    @Query("SELECT * FROM projects WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedProjects(): Flow<List<ProjectEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProject(project: ProjectEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProjects(projects: List<ProjectEntity>)
    @Query("UPDATE projects SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteProject(id: String, now: Long)
    @Query("UPDATE projects SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :id") suspend fun restoreProject(id: String, now: Long)
    @Query("DELETE FROM projects WHERE id = :id") suspend fun purgeProject(id: String)

    @Query("SELECT * FROM goals WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeGoals(): Flow<List<GoalEntity>>
    @Query("SELECT * FROM goals WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedGoals(): Flow<List<GoalEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGoal(goal: GoalEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGoals(goals: List<GoalEntity>)
    @Query("UPDATE goals SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteGoal(id: String, now: Long)
    @Query("UPDATE goals SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :id") suspend fun restoreGoal(id: String, now: Long)
    @Query("DELETE FROM goals WHERE id = :id") suspend fun purgeGoal(id: String)

    @Query("SELECT * FROM routines WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeRoutines(): Flow<List<RoutineEntity>>
    @Query("SELECT * FROM routines WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedRoutines(): Flow<List<RoutineEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertRoutine(routine: RoutineEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertRoutines(routines: List<RoutineEntity>)
    @Query("UPDATE routines SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteRoutine(id: String, now: Long)
    @Query("UPDATE routines SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :id") suspend fun restoreRoutine(id: String, now: Long)
    @Query("DELETE FROM routines WHERE id = :id") suspend fun purgeRoutine(id: String)
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM notes WHERE deletedAtUtc IS NULL ORDER BY isPinned DESC, updatedAtUtc DESC")
    fun observeNotes(): Flow<List<NoteEntity>>
    @Query("SELECT * FROM notes WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedNotes(): Flow<List<NoteEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertNote(note: NoteEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertNotes(notes: List<NoteEntity>)
    @Query("UPDATE notes SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteNote(id: String, now: Long)
    @Query("UPDATE notes SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :id") suspend fun restoreNote(id: String, now: Long)
    @Query("DELETE FROM notes WHERE id = :id") suspend fun purgeNote(id: String)

    @Query("SELECT * FROM resources WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeResources(): Flow<List<ResourceEntity>>
    @Query("SELECT * FROM resources WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedResources(): Flow<List<ResourceEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertResource(resource: ResourceEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertResources(resources: List<ResourceEntity>)
    @Query("UPDATE resources SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteResource(id: String, now: Long)
    @Query("UPDATE resources SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :id") suspend fun restoreResource(id: String, now: Long)
    @Query("DELETE FROM resources WHERE id = :id") suspend fun purgeResource(id: String)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions WHERE deletedAtUtc IS NULL ORDER BY epochDay DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>
    @Query("SELECT * FROM finance_transactions WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeletedTransactions(): Flow<List<FinanceTransactionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTransaction(tx: FinanceTransactionEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTransactions(txs: List<FinanceTransactionEntity>)
    @Query("UPDATE finance_transactions SET deletedAtUtc = :now WHERE id = :id") suspend fun softDeleteTransaction(id: String, now: Long)
    @Query("UPDATE finance_transactions SET deletedAtUtc = NULL WHERE id = :id") suspend fun restoreTransaction(id: String)
    @Query("DELETE FROM finance_transactions WHERE id = :id") suspend fun purgeTransaction(id: String)
}

@Dao
interface SyncDao {
    @Query("SELECT COUNT(*) FROM sync_operations") fun observePendingCount(): Flow<Int>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun enqueue(op: SyncOperationEntity)
    @Query("DELETE FROM sync_operations") suspend fun clearQueue()
}
