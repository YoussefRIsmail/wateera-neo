package com.wateera.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        HabitEntity::class,
        CalendarEventEntity::class,
        FinanceTransactionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class WateeraDatabase : RoomDatabase() {
    abstract fun wateeraDao(): WateeraDao
}
