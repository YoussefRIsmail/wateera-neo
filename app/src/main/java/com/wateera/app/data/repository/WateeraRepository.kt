package com.wateera.app.data.repository

import androidx.room.withTransaction
import com.wateera.app.core.database.*
import com.wateera.app.domain.DomainCalculators
import com.wateera.app.domain.RecurrenceEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WateeraBackupV2(
    val schemaVersion: Int = 3,
    val exportedAtUtc: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val events: List<CalendarEventEntity>,
    val projects: List<ProjectEntity>,
    val goals: List<GoalEntity>,
    val routines: List<RoutineEntity>,
    val notes: List<NoteEntity>,
    val resources: List<ResourceEntity>,
    val financeTransactions: List<FinanceTransactionEntity>
)

@Singleton
class WateeraRepository @Inject constructor(
    private val db: WateeraDatabase,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val calendarDao: CalendarDao,
    private val planningDao: PlanningDao,
    private val knowledgeDao: KnowledgeDao,
    private val financeDao: FinanceDao
) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }

    fun observeTasks(): Flow<List<TaskEntity>> = taskDao.observeActive()
    fun observeDeletedTasks(): Flow<List<TaskEntity>> = taskDao.observeDeleted()
    fun observeTask(id: String): Flow<TaskEntity?> = taskDao.observeById(id)
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = taskDao.observeSubtasks(taskId)
    fun observeHabits(): Flow<List<HabitEntity>> = habitDao.observeHabits()
    fun observeHabitLogs(): Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()
    fun observeEvents(): Flow<List<CalendarEventEntity>> = calendarDao.observeEvents()
    fun observeProjects(): Flow<List<ProjectEntity>> = planningDao.observeProjects()
    fun observeGoals(): Flow<List<GoalEntity>> = planningDao.observeGoals()
    fun observeRoutines(): Flow<List<RoutineEntity>> = planningDao.observeRoutines()
    fun observeNotes(): Flow<List<NoteEntity>> = knowledgeDao.observeNotes()
    fun observeResources(): Flow<List<ResourceEntity>> = knowledgeDao.observeResources()
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = financeDao.observeTransactions()

    suspend fun saveTask(task: TaskEntity) = taskDao.upsert(task.copy(updatedAtUtc = System.currentTimeMillis()))

    /** Completes a task and spawns its next recurring occurrence cleanly if recurrenceRule != NONE. */
    suspend fun toggleTaskWithRecurrence(task: TaskEntity) {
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
            if (newCompleted && task.recurrenceRule != "NONE") {
                val baseDay = task.dueEpochDay ?: today
                val nextDay = RecurrenceEngine.nextOccurrence(baseDay, task.recurrenceRule)
                if (nextDay != null) {
                    taskDao.upsert(
                        TaskEntity(
                            title = task.title,
                            notes = task.notes,
                            lifeArea = task.lifeArea,
                            projectId = task.projectId,
                            priority = task.priority,
                            status = ItemStatus.SCHEDULED.name,
                            dueEpochDay = nextDay,
                            dueTimeLabel = task.dueTimeLabel,
                            recurrenceRule = task.recurrenceRule,
                            reminderLabel = task.reminderLabel,
                            locationLabel = task.locationLabel
                        )
                    )
                }
            }
        }
    }

    suspend fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int) {
        if (title.isBlank()) return
        taskDao.upsertSubtask(SubtaskEntity(parentTaskId = taskId, title = title.trim(), subtitle = subtitle.trim(), toneIndex = toneIndex))
    }

    suspend fun toggleTaskFavorite(taskId: String, current: Boolean) =
        taskDao.setFavorite(taskId, !current, System.currentTimeMillis())

    suspend fun toggleSubtask(subtaskId: String, current: Boolean) =
        taskDao.setSubtaskCompleted(subtaskId, !current)

    suspend fun softDeleteTask(taskId: String) = taskDao.softDelete(taskId, System.currentTimeMillis())
    suspend fun restoreTask(taskId: String) = taskDao.restore(taskId, System.currentTimeMillis())
    suspend fun purgeTask(taskId: String) = taskDao.purge(taskId)

    suspend fun saveHabit(habit: HabitEntity) = habitDao.upsertHabit(habit)

    suspend fun toggleHabitLogToday(habitId: String) {
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            if (habitDao.hasLog(habitId, today) > 0) {
                habitDao.deleteLog(habitId, today)
            } else {
                habitDao.upsertLog(HabitLogEntity(habitId = habitId, epochDay = today))
            }
        }
    }

    suspend fun saveEvent(event: CalendarEventEntity) = calendarDao.upsert(event)

    suspend fun saveProject(name: String, description: String, lifeArea: String = "Work") {
        planningDao.upsertProject(ProjectEntity(name = name.trim(), description = description.trim(), lifeArea = lifeArea))
    }

    suspend fun advanceProject(project: ProjectEntity) {
        val next = if (project.manualProgressPercent >= 100) 0 else (project.manualProgressPercent + 20).coerceAtMost(100)
        planningDao.upsertProject(project.copy(manualProgressPercent = next, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun saveGoal(title: String, targetValue: Int = 10, unit: String = "steps") {
        planningDao.upsertGoal(GoalEntity(title = title.trim(), targetValue = targetValue.coerceAtLeast(1), unitLabel = unit))
    }

    suspend fun incrementGoal(goal: GoalEntity) {
        val next = (goal.currentValue + 1).coerceAtMost(goal.targetValue)
        planningDao.upsertGoal(goal.copy(currentValue = next, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun saveRoutine(title: String, stepsPipeSeparated: String) {
        val cleanSteps = stepsPipeSeparated.ifBlank { "Plan priorities|Deep focus block|Review & wrap up" }
        planningDao.upsertRoutine(RoutineEntity(title = title.trim(), stepsJson = cleanSteps))
    }

    suspend fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int) {
        val bit = 1 shl stepIndex
        val newMask = routine.completedMask xor bit
        planningDao.upsertRoutine(routine.copy(completedMask = newMask, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun resetRoutine(routine: RoutineEntity) {
        planningDao.upsertRoutine(routine.copy(completedMask = 0, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun saveNote(title: String, content: String, lifeArea: String = "Learning") {
        val links = DomainCalculators.extractBacklinks(content)
        knowledgeDao.upsertNote(
            NoteEntity(
                title = title.trim(),
                content = content.trim(),
                backlinksCsv = links.joinToString(","),
                lifeArea = lifeArea
            )
        )
    }

    suspend fun saveResource(title: String, url: String) {
        knowledgeDao.upsertResource(ResourceEntity(title = title.trim(), url = url.trim()))
    }

    suspend fun cycleResourceStatus(resource: ResourceEntity) {
        val next = when (resource.status) {
            "TO_READ" -> "IN_PROGRESS"
            "IN_PROGRESS" -> "COMPLETED"
            else -> "TO_READ"
        }
        knowledgeDao.upsertResource(resource.copy(status = next, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun saveTransaction(title: String, minorUnits: Long, isIncome: Boolean, category: String) {
        financeDao.upsertTransaction(
            FinanceTransactionEntity(
                title = title.trim(),
                amountMinorUnits = minorUnits,
                isIncome = isIncome,
                category = category,
                epochDay = LocalDate.now().toEpochDay()
            )
        )
    }


    suspend fun updateNote(existing: NoteEntity, newTitle: String, newContent: String) {
        val links = DomainCalculators.extractBacklinks(newContent)
        knowledgeDao.upsertNote(
            existing.copy(
                title = newTitle.trim().ifBlank { existing.title },
                content = newContent.trim(),
                backlinksCsv = links.joinToString(","),
                revisionCount = existing.revisionCount + 1,
                updatedAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun exportFinanceCsv(): String {
        val rows = financeDao.observeTransactions().first()
        val sb = StringBuilder("id,title,type,amount,currency,category,epochDay\n")
        rows.forEach { tx ->
            val type = if (tx.isIncome) "INCOME" else "EXPENSE"
            val formatted = DomainCalculators.formatMinorUnits(tx.amountMinorUnits, tx.currencyCode)
            val safeTitle = tx.title.replace("\"", "\"\"")
            sb.append("${tx.id},\"$safeTitle\",$type,\"$formatted\",${tx.currencyCode},${tx.category},${tx.epochDay}\n")
        }
        return sb.toString()
    }

    suspend fun exportBackupJson(): String {
        val payload = WateeraBackupV2(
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

    suspend fun ensureStarterDataIfEmpty() {
        if (taskDao.countAll() > 0) return
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            val heroProject = ProjectEntity(
                id = "proj-wateera-v2",
                name = "Wateera Android v2.0",
                description = "Clean Architecture + Tactile Outlined UI + Room v3",
                lifeArea = "Work",
                manualProgressPercent = 75
            )
            planningDao.upsertProject(heroProject)

            val heroTask = TaskEntity(
                id = "starter-schema-review",
                title = "مراجعة هيكل قاعدة البيانات المحلية وتعديل المخططات",
                notes = "التحقق من الفهارس وعلاقات المفاتيح الأجنبية ودعم RTL.",
                lifeArea = "المشاريع والمهام",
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
            taskDao.upsert(
                TaskEntity(
                    title = "Review Q1 engineering roadmap",
                    lifeArea = "Work",
                    projectId = heroProject.id,
                    priority = PriorityLevel.HIGH.name,
                    dueEpochDay = today,
                    dueTimeLabel = "11:00"
                )
            )
            taskDao.upsert(
                TaskEntity(
                    title = "Quarterly tax reserve calculation",
                    lifeArea = "Finance",
                    priority = PriorityLevel.MEDIUM.name,
                    dueEpochDay = today,
                    dueTimeLabel = "14:00",
                    isCompleted = true,
                    completedEpochDay = today
                )
            )
            taskDao.upsertSubtasks(
                listOf(
                    SubtaskEntity(parentTaskId = heroTask.id, title = "تدقيق ملفات ترحيل قاعدة بيانات Room", subtitle = "فحص الفهارس والمفاتيح الأجنبية", toneIndex = 0),
                    SubtaskEntity(parentTaskId = heroTask.id, title = "اختبار أداء استعلامات القوائم الضخمة", subtitle = "معدل 60 إطاراً على الأجهزة المتوسطة", toneIndex = 1),
                    SubtaskEntity(parentTaskId = heroTask.id, title = "مراجعة توافق نمط RTL مع اللغة العربية", subtitle = "فحص محاذاة العناصر والتنقل", toneIndex = 2)
                )
            )

            val h1 = HabitEntity(id = "hab-deep", title = "Deep work session", category = "Engineering", weeklyTargetDays = 5, targetDays = 14, toneIndex = 0)
            val h2 = HabitEntity(id = "hab-read", title = "Arabic reading practice", category = "Learning", weeklyTargetDays = 7, targetDays = 30, toneIndex = 1)
            val h3 = HabitEntity(id = "hab-walk", title = "Evening walk and stretching", category = "Health", weeklyTargetDays = 4, targetDays = 7, toneIndex = 2)
            habitDao.upsertHabit(h1)
            habitDao.upsertHabit(h2)
            habitDao.upsertHabit(h3)
            for (d in 0L..5L) { habitDao.upsertLog(HabitLogEntity(habitId = h2.id, epochDay = today - d)) }
            for (d in 1L..3L) { habitDao.upsertLog(HabitLogEntity(habitId = h1.id, epochDay = today - d)) }

            calendarDao.upsertAll(
                listOf(
                    CalendarEventEntity(
                        title = "Project Wateera Architecture Sync",
                        moduleLabel = "Engineering Module",
                        location = "Room 4B · Local Room",
                        epochDay = today,
                        startHour = 9,
                        durationMinutes = 90,
                        timeDisplay = "09:00 AM · 1h 30m · Room 4B",
                        toneIndex = 0
                    ),
                    CalendarEventEntity(
                        title = "Design System Token Audit",
                        moduleLabel = "UI/UX Team",
                        location = "Remote",
                        epochDay = today,
                        startHour = 10,
                        durationMinutes = 60,
                        timeDisplay = "10:00 AM · 1h · Remote",
                        toneIndex = 1
                    ),
                    CalendarEventEntity(
                        title = "Room Database Schema Review",
                        moduleLabel = "Backend Architecture",
                        location = "Office",
                        epochDay = today + 1,
                        startHour = 14,
                        durationMinutes = 45,
                        timeDisplay = "02:00 PM · 45m · Office",
                        toneIndex = 2
                    )
                )
            )
            planningDao.upsertGoal(GoalEntity(title = "Ship Wateera v2.0 Signed Release", lifeArea = "Work", currentValue = 8, targetValue = 10, unitLabel = "phases"))
            planningDao.upsertRoutine(RoutineEntity(title = "Morning Reset Routine", scheduleHint = "07:00 AM", stepsJson = "Hydrate & Stretch|Review Top 3 Priorities|Start 45m Deep Work"))
            knowledgeDao.upsertNote(
                NoteEntity(
                    title = "Wateera Clean Architecture",
                    content = "Offline-first Room v3 database linked with [[RecurrenceEngine]] and [[BiometricLockGate]].",
                    backlinksCsv = "RecurrenceEngine,BiometricLockGate",
                    lifeArea = "Work",
                    isPinned = true
                )
            )
            knowledgeDao.upsertResource(
                ResourceEntity(
                    title = "Android Jetpack Compose Material 3 Guidelines",
                    url = "https://developer.android.com/develop/ui/compose/designsystems/material3",
                    type = "DOCS",
                    status = "IN_PROGRESS"
                )
            )
        }
    }
}
