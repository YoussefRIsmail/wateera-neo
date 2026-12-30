package com.wateera.app.data.repository

import androidx.room.withTransaction
import com.wateera.app.data.local.*
import com.wateera.app.domain.engine.DomainCalculators
import com.wateera.app.domain.engine.RecurrenceEngine
import com.wateera.app.domain.repository.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WateeraBackupV3(
    val schemaVersion: Int = 4,
    val exportedAtUtc: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val financeTransactions: List<FinanceTransactionEntity> = emptyList()
)

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val calendarDao: CalendarDao,
    private val planningDao: PlanningDao,
    private val knowledgeDao: KnowledgeDao,
    private val syncDao: SyncDao
) : TaskRepository {
    override fun observeActive(): Flow<List<TaskEntity>> = taskDao.observeActive()
    override fun observeArchived(): Flow<List<TaskEntity>> = taskDao.observeArchived()
    override fun observeDeleted(): Flow<List<TaskEntity>> = taskDao.observeDeleted()
    override fun observeById(id: String): Flow<TaskEntity?> = taskDao.observeById(id)
    override fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = taskDao.observeSubtasks(taskId)

    override suspend fun save(task: TaskEntity) {
        db.withTransaction {
            taskDao.upsert(task.copy(updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = task.id, operation = "UPSERT"))
        }
    }

    override suspend fun toggleCompleteWithRecurrence(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val newCompleted = !task.isCompleted
        db.withTransaction {
            taskDao.upsert(
                task.copy(
                    isCompleted = newCompleted,
                    status = if (newCompleted) ItemStatus.COMPLETED.name else ItemStatus.NEXT.name,
                    completedEpochDay = if (newCompleted) today else null,
                    updatedAtUtc = now
                )
            )
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = task.id, operation = "UPSERT"))
            if (newCompleted && task.recurrenceRule != "NONE") {
                val nextDay = RecurrenceEngine.nextOccurrence(task.dueEpochDay ?: today, task.recurrenceRule)
                if (nextDay != null) {
                    val nextTask = TaskEntity(
                        title = task.title, notes = task.notes, lifeArea = task.lifeArea, projectId = task.projectId,
                        priority = task.priority, status = ItemStatus.SCHEDULED.name, dueEpochDay = nextDay,
                        dueTimeLabel = task.dueTimeLabel, recurrenceRule = task.recurrenceRule,
                        reminderLabel = task.reminderLabel, locationLabel = task.locationLabel
                    )
                    taskDao.upsert(nextTask)
                    syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = nextTask.id, operation = "UPSERT"))
                }
            }
        }
    }

    override suspend fun toggleFavorite(taskId: String, current: Boolean) = taskDao.setFavorite(taskId, !current, System.currentTimeMillis())
    override suspend fun archive(taskId: String) = taskDao.setArchived(taskId, true, System.currentTimeMillis())
    override suspend fun softDelete(taskId: String) {
        db.withTransaction {
            taskDao.softDelete(taskId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "DELETE"))
        }
    }
    override suspend fun restore(taskId: String) = taskDao.restore(taskId, System.currentTimeMillis())
    override suspend fun purge(taskId: String) = taskDao.purge(taskId)
    override suspend fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int) {
        if (title.isNotBlank()) taskDao.upsertSubtask(SubtaskEntity(parentTaskId = taskId, title = title.trim(), subtitle = subtitle.trim(), toneIndex = toneIndex))
    }
    override suspend fun toggleSubtask(subtaskId: String, current: Boolean) = taskDao.setSubtaskCompleted(subtaskId, !current)

    override suspend fun seedStarterIfEmpty() {
        if (taskDao.countAll() > 0) return
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            val heroProject = ProjectEntity(id = "proj-wateera-v3", name = "Wateera v3.0 Clean Architecture", description = "Domain UseCases + 7 Repositories + SAF Backup", lifeArea = "Work", manualProgressPercent = 85)
            planningDao.upsertProject(heroProject)
            val heroTask = TaskEntity(
                id = "starter-schema-review",
                title = "مراجعة هيكل قاعدة البيانات المحلية وتعديل المخططات",
                notes = "التحقق من الفهارس وعلاقات المفاتيح الأجنبية ودعم RTL.",
                lifeArea = "Work",
                projectId = heroProject.id,
                priority = PriorityLevel.HIGH.name,
                status = ItemStatus.IN_PROGRESS.name,
                dueEpochDay = today + 1,
                dueTimeLabel = "14:00",
                recurrenceRule = "WEEKDAYS",
                reminderLabel = "30m",
                locationLabel = "المكتب الرئيسي"
            )
            taskDao.upsert(heroTask)
            taskDao.upsert(TaskEntity(title = "Review Q1 engineering roadmap", lifeArea = "Work", projectId = heroProject.id, priority = PriorityLevel.HIGH.name, dueEpochDay = today, dueTimeLabel = "11:00"))
            taskDao.upsert(TaskEntity(title = "Quarterly tax reserve calculation", lifeArea = "Finance", priority = PriorityLevel.MEDIUM.name, dueEpochDay = today, dueTimeLabel = "14:00", isCompleted = true, completedEpochDay = today))
            taskDao.upsertSubtasks(
                listOf(
                    SubtaskEntity(parentTaskId = heroTask.id, title = "تدقيق ملفات ترحيل قاعدة بيانات Room", subtitle = "فحص الفهارس والمفاتيح الأجنبية", toneIndex = 0),
                    SubtaskEntity(parentTaskId = heroTask.id, title = "اختبار أداء استعلامات القوائم الضخمة", subtitle = "معدل 60 إطاراً على الأجهزة المتوسطة", toneIndex = 1),
                    SubtaskEntity(parentTaskId = heroTask.id, title = "مراجعة توافق نمط RTL مع اللغة العربية", subtitle = "فحص محاذاة العناصر والتنقل", toneIndex = 2)
                )
            )
            val h1 = HabitEntity(id = "hab-deep", title = "Deep work session", category = "Work", weeklyTargetDays = 5, targetDays = 14, toneIndex = 0)
            val h2 = HabitEntity(id = "hab-read", title = "Arabic reading practice", category = "Learning", weeklyTargetDays = 7, targetDays = 30, toneIndex = 1)
            val h3 = HabitEntity(id = "hab-walk", title = "Evening walk and stretching", category = "Health", weeklyTargetDays = 4, targetDays = 7, toneIndex = 2)
            habitDao.upsertHabits(listOf(h1, h2, h3))
            for (d in 0L..6L) habitDao.upsertLog(HabitLogEntity(habitId = h2.id, epochDay = today - d))
            for (d in 1L..4L) habitDao.upsertLog(HabitLogEntity(habitId = h1.id, epochDay = today - d))
            calendarDao.upsertAll(
                listOf(
                    CalendarEventEntity(title = "Project Wateera Architecture Sync", moduleLabel = "Work", location = "Room 4B", epochDay = today, startHour = 9, durationMinutes = 90, timeDisplay = "09:00 · 1h 30m · Room 4B", toneIndex = 0),
                    CalendarEventEntity(title = "Design System Token Audit", moduleLabel = "Work", location = "Remote", epochDay = today, startHour = 10, durationMinutes = 60, timeDisplay = "10:00 · 1h · Remote", toneIndex = 1),
                    CalendarEventEntity(title = "Room Database Schema Review", moduleLabel = "Learning", location = "Office", epochDay = today + 1, startHour = 14, durationMinutes = 45, timeDisplay = "14:00 · 45m · Office", toneIndex = 2)
                )
            )
            planningDao.upsertGoal(GoalEntity(title = "Ship Wateera v3.0 Signed Release", lifeArea = "Work", currentValue = 9, targetValue = 10, unitLabel = "phases"))
            planningDao.upsertRoutine(RoutineEntity(title = "Morning Reset Routine", scheduleHint = "07:00 AM", stepsJson = "Hydrate & Stretch|Review Top 3 Priorities|Start 45m Deep Work"))
            knowledgeDao.upsertNote(NoteEntity(title = "Wateera Clean Architecture", content = "Decoupled Domain UseCases linked with [[RecurrenceEngine]] and [[SAF Backup]].", backlinksCsv = "RecurrenceEngine,SAF Backup", lifeArea = "Work", isPinned = true))
            knowledgeDao.upsertResource(ResourceEntity(title = "Jetpack Compose Material 3 Guidelines", url = "https://developer.android.com/develop/ui/compose/designsystems/material3", type = "DOCS", status = "IN_PROGRESS"))
        }
    }
}

@Singleton
class HabitRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val habitDao: HabitDao,
    private val syncDao: SyncDao
) : HabitRepository {
    override fun observeHabits(): Flow<List<HabitEntity>> = habitDao.observeHabits()
    override fun observeLogs(): Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()
    override suspend fun saveHabit(habit: HabitEntity) {
        db.withTransaction {
            habitDao.upsertHabit(habit)
            syncDao.enqueue(SyncOperationEntity(entityType = "HABIT", entityId = habit.id, operation = "UPSERT"))
        }
    }
    override suspend fun toggleToday(habitId: String) {
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            if (habitDao.hasLog(habitId, today) > 0) habitDao.deleteLog(habitId, today)
            else habitDao.upsertLog(HabitLogEntity(habitId = habitId, epochDay = today))
            syncDao.enqueue(SyncOperationEntity(entityType = "HABIT_LOG", entityId = "$habitId:$today", operation = "UPSERT"))
        }
    }
    override suspend fun deleteHabit(habitId: String) = habitDao.softDeleteHabit(habitId, System.currentTimeMillis())
}

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val calendarDao: CalendarDao,
    private val syncDao: SyncDao
) : CalendarRepository {
    override fun observeEvents(): Flow<List<CalendarEventEntity>> = calendarDao.observeEvents()
    override suspend fun saveEvent(event: CalendarEventEntity) {
        calendarDao.upsert(event)
        syncDao.enqueue(SyncOperationEntity(entityType = "EVENT", entityId = event.id, operation = "UPSERT"))
    }
    override suspend fun deleteEvent(eventId: String) = calendarDao.softDelete(eventId, System.currentTimeMillis())
}

@Singleton
class PlanningRepositoryImpl @Inject constructor(
    private val planningDao: PlanningDao
) : PlanningRepository {
    override fun observeProjects(): Flow<List<ProjectEntity>> = planningDao.observeProjects()
    override fun observeGoals(): Flow<List<GoalEntity>> = planningDao.observeGoals()
    override fun observeRoutines(): Flow<List<RoutineEntity>> = planningDao.observeRoutines()
    override suspend fun saveProject(name: String, description: String, lifeArea: String) =
        planningDao.upsertProject(ProjectEntity(name = name.trim(), description = description.trim(), lifeArea = lifeArea))
    override suspend fun advanceProject(project: ProjectEntity) {
        val next = if (project.manualProgressPercent >= 100) 0 else (project.manualProgressPercent + 20).coerceAtMost(100)
        planningDao.upsertProject(project.copy(manualProgressPercent = next, updatedAtUtc = System.currentTimeMillis()))
    }
    override suspend fun deleteProject(id: String) = planningDao.softDeleteProject(id, System.currentTimeMillis())
    override suspend fun saveGoal(title: String, targetValue: Int, unit: String) =
        planningDao.upsertGoal(GoalEntity(title = title.trim(), targetValue = targetValue.coerceAtLeast(1), unitLabel = unit))
    override suspend fun adjustGoal(goal: GoalEntity, delta: Int) {
        val next = (goal.currentValue + delta).coerceIn(0, goal.targetValue)
        planningDao.upsertGoal(goal.copy(currentValue = next, updatedAtUtc = System.currentTimeMillis()))
    }
    override suspend fun deleteGoal(id: String) = planningDao.softDeleteGoal(id, System.currentTimeMillis())
    override suspend fun saveRoutine(title: String, stepsPipeSeparated: String) {
        val steps = stepsPipeSeparated.ifBlank { "Plan priorities|Deep focus block|Review & wrap up" }
        planningDao.upsertRoutine(RoutineEntity(title = title.trim(), stepsJson = steps))
    }
    override suspend fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int) =
        planningDao.upsertRoutine(routine.copy(completedMask = routine.completedMask xor (1 shl stepIndex), updatedAtUtc = System.currentTimeMillis()))
    override suspend fun resetRoutine(routine: RoutineEntity) =
        planningDao.upsertRoutine(routine.copy(completedMask = 0, updatedAtUtc = System.currentTimeMillis()))
    override suspend fun deleteRoutine(id: String) = planningDao.softDeleteRoutine(id, System.currentTimeMillis())
}

@Singleton
class KnowledgeRepositoryImpl @Inject constructor(
    private val knowledgeDao: KnowledgeDao
) : KnowledgeRepository {
    override fun observeNotes(): Flow<List<NoteEntity>> = knowledgeDao.observeNotes()
    override fun observeResources(): Flow<List<ResourceEntity>> = knowledgeDao.observeResources()
    override suspend fun saveNote(title: String, content: String, lifeArea: String) {
        val links = DomainCalculators.extractBacklinks(content)
        knowledgeDao.upsertNote(NoteEntity(title = title.trim(), content = content.trim(), backlinksCsv = links.joinToString(","), lifeArea = lifeArea))
    }
    override suspend fun updateNote(existing: NoteEntity, title: String, content: String) {
        val links = DomainCalculators.extractBacklinks(content)
        knowledgeDao.upsertNote(existing.copy(title = title.trim().ifBlank { existing.title }, content = content.trim(), backlinksCsv = links.joinToString(","), revisionCount = existing.revisionCount + 1, updatedAtUtc = System.currentTimeMillis()))
    }
    override suspend fun togglePinNote(existing: NoteEntity) =
        knowledgeDao.upsertNote(existing.copy(isPinned = !existing.isPinned, updatedAtUtc = System.currentTimeMillis()))
    override suspend fun deleteNote(id: String) = knowledgeDao.softDeleteNote(id, System.currentTimeMillis())
    override suspend fun saveResource(title: String, url: String) = knowledgeDao.upsertResource(ResourceEntity(title = title.trim(), url = url.trim()))
    override suspend fun cycleResourceStatus(resource: ResourceEntity) {
        val next = when (resource.status) { "TO_READ" -> "IN_PROGRESS"; "IN_PROGRESS" -> "COMPLETED"; else -> "TO_READ" }
        knowledgeDao.upsertResource(resource.copy(status = next, updatedAtUtc = System.currentTimeMillis()))
    }
    override suspend fun deleteResource(id: String) = knowledgeDao.softDeleteResource(id, System.currentTimeMillis())
}

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val financeDao: FinanceDao
) : FinanceRepository {
    override fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = financeDao.observeTransactions()
    override suspend fun saveTransaction(title: String, minorUnits: Long, isIncome: Boolean, category: String) =
        financeDao.upsertTransaction(FinanceTransactionEntity(title = title.trim(), amountMinorUnits = minorUnits, isIncome = isIncome, category = category, epochDay = LocalDate.now().toEpochDay()))
    override suspend fun deleteTransaction(id: String) = financeDao.softDeleteTransaction(id, System.currentTimeMillis())
    override suspend fun exportCsv(): String {
        val rows = financeDao.observeTransactions().first()
        val sb = StringBuilder("id,title,type,amount,currency,category,epochDay\n")
        rows.forEach { tx ->
            val type = if (tx.isIncome) "INCOME" else "EXPENSE"
            val formatted = DomainCalculators.formatMinorUnits(tx.amountMinorUnits, tx.currencyCode)
            val safe = tx.title.replace("\"", "\"\"")
            sb.append("${tx.id},\"$safe\",$type,\"$formatted\",${tx.currencyCode},${tx.category},${tx.epochDay}\n")
        }
        return sb.toString()
    }
}

@Singleton
class BackupSyncRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val calendarDao: CalendarDao,
    private val planningDao: PlanningDao,
    private val knowledgeDao: KnowledgeDao,
    private val financeDao: FinanceDao,
    private val syncDao: SyncDao
) : BackupSyncRepository {
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    override fun observePendingSyncCount(): Flow<Int> = syncDao.observePendingCount()

    override suspend fun exportFullBackupJson(): String {
        val payload = WateeraBackupV3(
            tasks = taskDao.observeActive().first(),
            habits = habitDao.observeHabits().first(),
            habitLogs = habitDao.observeAllLogs().first(),
            events = calendarDao.observeEvents().first(),
            projects = planningDao.observeProjects().first(),
            goals = planningDao.observeGoals().first(),
            routines = planningDao.observeRoutines().first(),
            notes = knowledgeDao.observeNotes().first(),
            resources = knowledgeDao.observeResources().first(),
            financeTransactions = financeDao.observeTransactions().first()
        )
        return json.encodeToString(payload)
    }

    override suspend fun restoreFromBackupJson(jsonText: String): Boolean {
        return try {
            val payload = json.decodeFromString<WateeraBackupV3>(jsonText)
            db.withTransaction {
                taskDao.upsertAll(payload.tasks)
                habitDao.upsertHabits(payload.habits)
                habitDao.upsertLogs(payload.habitLogs)
                calendarDao.upsertAll(payload.events)
                planningDao.upsertProjects(payload.projects)
                planningDao.upsertGoals(payload.goals)
                planningDao.upsertRoutines(payload.routines)
                knowledgeDao.upsertNotes(payload.notes)
                knowledgeDao.upsertResources(payload.resources)
                financeDao.upsertTransactions(payload.financeTransactions)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun markQueueSynced() = syncDao.clearQueue()
}
