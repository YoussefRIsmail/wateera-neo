package com.wateera.app.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WateeraDao {
    @Query("SELECT * FROM tasks WHERE deletedAtUtc IS NULL ORDER BY isCompleted ASC, updatedAtUtc DESC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId AND deletedAtUtc IS NULL LIMIT 1")
    fun observeTaskById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM subtasks WHERE parentTaskId = :taskId")
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtask(subtask: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("UPDATE tasks SET isCompleted = :completed, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: String, completed: Boolean, now: Long)

    @Query("UPDATE tasks SET isFavorite = :favorite, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun setTaskFavorite(taskId: String, favorite: Boolean, now: Long)

    @Query("UPDATE subtasks SET isCompleted = :completed WHERE id = :subtaskId")
    suspend fun setSubtaskCompleted(subtaskId: String, completed: Boolean)

    @Query("UPDATE tasks SET deletedAtUtc = :now, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun softDeleteTask(taskId: String, now: Long)

    @Query("UPDATE tasks SET deletedAtUtc = NULL, updatedAtUtc = :now WHERE id = :taskId")
    suspend fun restoreTask(taskId: String, now: Long)

    @Query("SELECT * FROM habits WHERE deletedAtUtc IS NULL ORDER BY currentStreak DESC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("SELECT * FROM calendar_events WHERE deletedAtUtc IS NULL ORDER BY epochDay ASC, startHour ASC")
    fun observeEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: CalendarEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<CalendarEventEntity>)

    @Query("SELECT * FROM notes WHERE deletedAtUtc IS NULL ORDER BY isPinned DESC, updatedAtUtc DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("SELECT * FROM projects WHERE deletedAtUtc IS NULL ORDER BY updatedAtUtc DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("SELECT * FROM finance_transactions WHERE deletedAtUtc IS NULL ORDER BY epochDay DESC")
    fun observeFinanceTransactions(): Flow<List<FinanceTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: FinanceTransactionEntity)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countTasks(): Int
}
