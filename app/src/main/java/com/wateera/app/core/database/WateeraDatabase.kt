package com.wateera.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        CalendarEventEntity::class,
        ProjectEntity::class,
        GoalEntity::class,
        RoutineEntity::class,
        NoteEntity::class,
        ResourceEntity::class,
        FinanceTransactionEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class WateeraDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun calendarDao(): CalendarDao
    abstract fun planningDao(): PlanningDao
    abstract fun knowledgeDao(): KnowledgeDao
    abstract fun financeDao(): FinanceDao
}
