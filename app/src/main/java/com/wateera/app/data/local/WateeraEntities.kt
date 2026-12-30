package com.wateera.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

enum class ItemModuleType { TASK, HABIT, EVENT, NOTE, PROJECT, GOAL, ROUTINE, RESOURCE }
enum class PriorityLevel { NONE, LOW, MEDIUM, HIGH, URGENT }
enum class ItemStatus { INBOX, NEXT, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED }

@Serializable
@Entity(tableName = "tasks", indices = [Index("deletedAtUtc"), Index("isArchived"), Index("dueEpochDay"), Index("projectId")])
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val lifeArea: String = "Work",
    val projectId: String? = null,
    val priority: String = PriorityLevel.MEDIUM.name,
    val status: String = ItemStatus.NEXT.name,
    val dueEpochDay: Long? = null,
    val dueTimeLabel: String = "",
    val recurrenceRule: String = "NONE",
    val reminderLabel: String = "",
    val locationLabel: String = "",
    val isFavorite: Boolean = false,
    val isCompleted: Boolean = false,
    val isArchived: Boolean = false,
    val completedEpochDay: Long? = null,
    val createdAtUtc: Long = System.currentTimeMillis(),
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null,
    val revision: Long = 1L
)

@Serializable
@Entity(
    tableName = "subtasks",
    foreignKeys = [ForeignKey(TaskEntity::class, ["id"], ["parentTaskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("parentTaskId")]
)
data class SubtaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val parentTaskId: String,
    val title: String,
    val subtitle: String = "",
    val toneIndex: Int = 0,
    val isCompleted: Boolean = false
)

@Serializable
@Entity(tableName = "habits", indices = [Index("deletedAtUtc")])
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Personal",
    val weeklyTargetDays: Int = 5,
    val targetDays: Int = 14,
    val toneIndex: Int = 0,
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(
    tableName = "habit_logs",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["habitId", "epochDay"], unique = true), Index("epochDay")]
)
data class HabitLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val epochDay: Long,
    val note: String = "",
    val recordedAtUtc: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "calendar_events", indices = [Index("epochDay"), Index("deletedAtUtc")])
data class CalendarEventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val moduleLabel: String = "Work",
    val location: String = "",
    val epochDay: Long,
    val startHour: Int,
    val durationMinutes: Int = 60,
    val timeDisplay: String,
    val toneIndex: Int = 0,
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "projects", indices = [Index("deletedAtUtc")])
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val lifeArea: String = "Work",
    val manualProgressPercent: Int = 0,
    val toneIndex: Int = 0,
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "goals", indices = [Index("deletedAtUtc")])
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val lifeArea: String = "Learning",
    val currentValue: Int = 0,
    val targetValue: Int = 10,
    val unitLabel: String = "milestones",
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "routines", indices = [Index("deletedAtUtc")])
data class RoutineEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val scheduleHint: String = "Daily",
    val stepsJson: String = "",
    val completedMask: Int = 0,
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "notes", indices = [Index("deletedAtUtc"), Index("updatedAtUtc")])
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val backlinksCsv: String = "",
    val lifeArea: String = "Learning",
    val revisionCount: Int = 1,
    val isPinned: Boolean = false,
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "resources", indices = [Index("deletedAtUtc")])
data class ResourceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String = "",
    val type: String = "ARTICLE",
    val status: String = "TO_READ",
    val updatedAtUtc: Long = System.currentTimeMillis(),
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "finance_transactions", indices = [Index("epochDay"), Index("deletedAtUtc")])
data class FinanceTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amountMinorUnits: Long,
    val currencyCode: String = "EGP",
    val isIncome: Boolean = false,
    val category: String = "General",
    val epochDay: Long,
    val deletedAtUtc: Long? = null
)

@Serializable
@Entity(tableName = "sync_operations", indices = [Index("createdAtUtc")])
data class SyncOperationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String,
    val entityId: String,
    val operation: String, // UPSERT or DELETE
    val createdAtUtc: Long = System.currentTimeMillis()
)
