package com.wateera.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        HabitEntity::class,
        CalendarEventEntity::class,
        NoteEntity::class,
        ProjectEntity::class,
        FinanceTransactionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class WateeraDatabase : RoomDatabase() {
    abstract fun wateeraDao(): WateeraDao
}
