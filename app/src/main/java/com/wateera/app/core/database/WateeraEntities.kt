package com.wateera.app.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class ItemModuleType { TASK, HABIT, EVENT, PROJECT, GOAL, NOTE, RESOURCE, FINANCE }
enum class PriorityLevel { NONE, LOW, MEDIUM, HIGH, URGENT }
enum class ItemStatus { INBOX, NEXT, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED }
enum class SyncState { LOCAL_ONLY, PENDING_UPLOAD, SYNCED, CONFLICT }

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["deletedAtUtc"]),
        Index(value = ["dueEpochDay"]),
        Index(value = ["status"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val lifeArea: String = "Work",
    val moduleType: String = ItemModuleType.TASK.name,
    val priority: String = PriorityLevel.MEDIUM.name,
    val status: String = ItemStatus.NEXT.name,
    val dueEpochDay: Long? = null,
    val dueTimeLabel: String = "",
    val recurrenceLabel: String = "",
    val reminderLabel: String = "",
    val locationLabel: String = "",
    val isFavorite: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAtUtc: Long = System.currentTimeMillis(),
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null,
    val revision: Long = 1L,
    val syncState: String = SyncState.LOCAL_ONLY.name
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentTaskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["parentTaskId"])]
)
data class SubtaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val parentTaskId: String,
    val title: String,
    val subtitle: String = "",
    val toneIndex: Int = 0, // 0=Emerald, 1=Lilac, 2=Lime
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "habits",
    indices = [Index(value = ["deletedAtUtc"])]
)
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Personal",
    val weeklyTargetDays: Int = 5,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val targetDays: Int = 14,
    val toneIndex: Int = 0,
    val completedTodayEpochDay: Long? = null,
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Entity(
    tableName = "calendar_events",
    indices = [Index(value = ["epochDay"]), Index(value = ["deletedAtUtc"])]
)
data class CalendarEventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val moduleLabel: String = "Work",
    val location: String = "",
    val epochDay: Long,
    val startHour: Int, // 0..23
    val durationMinutes: Int = 60,
    val timeDisplay: String,
    val toneIndex: Int = 0,
    val deletedAtUtc: Long? = null
)

@Entity(
    tableName = "finance_transactions",
    indices = [Index(value = ["epochDay"]), Index(value = ["deletedAtUtc"])]
)
data class FinanceTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    /** Stored strictly in integer minor units (e.g., piasters/cents) to avoid floating-point errors */
    val amountMinorUnits: Long,
    val currencyCode: String = "EGP",
    val isIncome: Boolean = false,
    val category: String = "General",
    val epochDay: Long,
    val deletedAtUtc: Long? = null
)
