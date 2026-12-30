package com.wateera.app.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NULL ORDER BY isCompleted ASC, updatedAtUtc DESC")
    fun observeActive(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NOT NULL ORDER BY deletedAtUtc DESC")
    fun observeDeleted(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAtUtc IS NULL LIMIT 1")
    fun observeById(id: String): Flow<TaskEntity?>

    @Query("SELECT * FROM subtasks WHERE parentTaskId = :taskId")
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtask(subtask: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("UPDATE tasks SET isFavorite = :favorite, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun setFavorite(taskId: String, favorite: Boolean, now: Long)

    @Query("UPDATE subtasks SET isCompleted = :completed WHERE id = :subtaskId")
    suspend fun setSubtaskCompleted(subtaskId: String, completed: Boolean)

    @Query("UPDATE tasks SET deletedAtUtc = :now, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun softDelete(taskId: String, now: Long)

    @Query("UPDATE tasks SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun restore(taskId: String, now: Long)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun purge(taskId: String)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countAll(): Int
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: String, epochDay: Long)

    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun hasLog(habitId: String, epochDay: Long): Int
}

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendar_events WHERE deletedAtUtc IS NULL ORDER BY epochDay ASC, startHour ASC")
    fun observeEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: CalendarEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(events: List<CalendarEventEntity>)
}

@Dao
interface PlanningDao {
    @Query("SELECT * FROM projects WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("SELECT * FROM goals WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Query("SELECT * FROM routines WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM notes WHERE deletedAtUtc IS NULL ORDER BY isPinned DESC, updatedAtUtc DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("SELECT * FROM resources WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeResources(): Flow<List<ResourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResource(resource: ResourceEntity)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions WHERE deletedAtUtc IS NULL ORDER BY epochDay DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: FinanceTransactionEntity)
}
