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
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WateeraBackupV3(
    val schemaVersion: Int = 4,
    val exportedAtUtc: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasks: List<SubtaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val finance: List<FinanceTransactionEntity> = emptyList()
)

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val calendarDao: CalendarDao,
    private val planningDao: PlanningDao,
    private val knowledgeDao: KnowledgeDao,
    private val financeDao: FinanceDao,
    private val syncDao: SyncDao
) : TaskRepository {
    override fun observeActive(): Flow<List<TaskEntity>> = taskDao.observeActive()
    override fun observeArchived(): Flow<List<TaskEntity>> = taskDao.observeArchived()
    override fun observeDeleted(): Flow<List<TaskEntity>> = taskDao.observeDeleted()
    override fun observeById(id: String): Flow<TaskEntity?> = taskDao.observeById(id)
    override fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = taskDao.observeSubtasks(taskId)

    override suspend fun save(task: TaskEntity) {
        db.withTransaction {
            val updated = task.copy(updatedAtUtc = System.currentTimeMillis(), revision = task.revision + 1)
            taskDao.upsert(updated)
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = updated.id, operation = "UPSERT"))
        }
    }

    override suspend fun toggleCompleteWithRecurrence(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val nextDone = !task.isCompleted
        db.withTransaction {
            taskDao.upsert(
                task.copy(
                    isCompleted = nextDone,
                    status = if (nextDone) ItemStatus.COMPLETED.name else ItemStatus.NEXT.name,
                    completedEpochDay = if (nextDone) today else null,
                    updatedAtUtc = now,
                    revision = task.revision + 1
                )
            )
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = task.id, operation = "UPSERT"))
            if (nextDone) {
                val baseDay = task.dueEpochDay ?: today
                val nextDay = RecurrenceEngine.nextOccurrence(baseDay, task.recurrenceRule)
                if (nextDay != null) {
                    val spawned = task.copy(
                        id = UUID.randomUUID().toString(),
                        isCompleted = false,
                        status = ItemStatus.SCHEDULED.name,
                        dueEpochDay = nextDay,
                        completedEpochDay = null,
                        createdAtUtc = now,
                        updatedAtUtc = now,
                        revision = 1L
                    )
                    taskDao.upsert(spawned)
                    syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = spawned.id, operation = "UPSERT"))
                }
            }
        }
    }

    override suspend fun cycleStatus(task: TaskEntity) {
        val order = listOf(ItemStatus.INBOX.name, ItemStatus.NEXT.name, ItemStatus.IN_PROGRESS.name, ItemStatus.COMPLETED.name)
        val idx = order.indexOf(task.status).let { if (it < 0) 1 else (it + 1) % order.size }
        val nextStatus = order[idx]
        val done = nextStatus == ItemStatus.COMPLETED.name
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            taskDao.updateStatus(task.id, nextStatus, done, if (done) today else null, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = task.id, operation = "UPSERT"))
        }
    }

    override suspend fun duplicate(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val copy = task.copy(
            id = UUID.randomUUID().toString(),
            title = "${task.title} (Copy)",
            isCompleted = false,
            completedEpochDay = null,
            status = ItemStatus.NEXT.name,
            createdAtUtc = now,
            updatedAtUtc = now,
            revision = 1L
        )
        db.withTransaction {
            taskDao.upsert(copy)
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = copy.id, operation = "UPSERT"))
        }
    }

    override suspend fun rescheduleToTomorrow(taskId: String) {
        val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
        db.withTransaction {
            taskDao.updateDueDate(taskId, tomorrow, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "UPSERT"))
        }
    }

    override suspend fun toggleFavorite(taskId: String, current: Boolean) {
        taskDao.setFavorite(taskId, !current, System.currentTimeMillis())
    }

    override suspend fun archive(taskId: String) {
        db.withTransaction {
            taskDao.setArchived(taskId, true, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "UPSERT"))
        }
    }

    override suspend fun softDelete(taskId: String) {
        db.withTransaction {
            taskDao.softDelete(taskId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "DELETE"))
        }
    }

    override suspend fun restore(taskId: String) {
        db.withTransaction {
            taskDao.restore(taskId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "UPSERT"))
        }
    }

    override suspend fun purge(taskId: String) = taskDao.purge(taskId)

    override suspend fun addSubtask(taskId: String, title: String, subtitle: String, toneIndex: Int) {
        if (title.isBlank()) return
        taskDao.upsertSubtask(SubtaskEntity(parentTaskId = taskId, title = title.trim(), subtitle = subtitle.trim(), toneIndex = toneIndex))
    }

    override suspend fun toggleSubtask(subtaskId: String, current: Boolean) = taskDao.setSubtaskCompleted(subtaskId, !current)

    override suspend fun deleteSubtask(subtaskId: String) = taskDao.deleteSubtask(subtaskId)

    override suspend fun carryOverUnfinishedTodayToTomorrow(): Int {
        val today = LocalDate.now().toEpochDay()
        val tomorrow = today + 1L
        val active = taskDao.observeActive().first()
        val overdueOrToday = active.filter { !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay <= today }
        if (overdueOrToday.isEmpty()) return 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            overdueOrToday.forEach { t ->
                val updated = t.copy(dueEpochDay = tomorrow, updatedAtUtc = now)
                taskDao.upsert(updated)
                syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = updated.id, operation = "UPSERT"))
            }
        }
        return overdueOrToday.size
    }

    override suspend fun seedStarterIfEmpty(isArabic: Boolean) {
        if (taskDao.countAll() > 0) return
        val today = LocalDate.now().toEpochDay()
        val p1 = ProjectEntity(
            id = "proj-wateera-v3",
            name = if (isArabic) "مساحة وتيرة الشخصية" else "Wateera LifeOS",
            description = if (isArabic) "مساحتك اليومية لتنظيم المهام والعادات والأفكار بهدوء" else "Personal daily planning & knowledge workspace",
            lifeArea = "Work",
            manualProgressPercent = 65,
            toneIndex = 0
        )
        val t1 = TaskEntity(
            id = "task-hero-1",
            title = if (isArabic) "تحديد أهم 3 أولويات لهذا الأسبوع" else "Review weekly personal & work priorities",
            notes = if (isArabic) "رتّب أهداف الأسبوع وخصص وقتاً هادئاً للعمل العميق." else "Align weekly goals, milestones, and time blocks.",
            lifeArea = "Work",
            projectId = p1.id,
            priority = PriorityLevel.HIGH.name,
            status = ItemStatus.IN_PROGRESS.name,
            dueEpochDay = today,
            dueTimeLabel = "11:00",
            recurrenceRule = "WEEKDAYS",
            reminderLabel = if (isArabic) "قبل 30 دقيقة" else "30m before",
            locationLabel = if (isArabic) "المكتب المنزلي" else "Home Office"
        )
        val t2 = TaskEntity(
            id = "task-2",
            title = if (isArabic) "مراجعة الميزانية والمصروفات الشهرية" else "Monthly budget & reserve check",
            notes = if (isArabic) "التأكد من الفواتير القادمة وهدف الادخار." else "Verify totals and upcoming bills.",
            lifeArea = "Finance",
            priority = PriorityLevel.MEDIUM.name,
            status = ItemStatus.SCHEDULED.name,
            dueEpochDay = today,
            dueTimeLabel = "14:00",
            recurrenceRule = "MONTHLY",
            reminderLabel = if (isArabic) "قبل 15 دقيقة" else "15m before"
        )
        val t3 = TaskEntity(
            id = "task-3",
            title = if (isArabic) "قائمة مشتريات المنزل الأسبوعية" else "Family grocery & home restocking",
            notes = if (isArabic) "مراجعة الاحتياجات الأساسية قبل نهاية الأسبوع." else "Weekly essentials checklist.",
            lifeArea = "Home",
            priority = PriorityLevel.LOW.name,
            status = ItemStatus.INBOX.name,
            dueEpochDay = today + 1,
            recurrenceRule = "WEEKLY"
        )
        val h1 = HabitEntity(id = "hab-1", title = if (isArabic) "جلسة تركيز عميق (25 دقيقة)" else "Deep work focus block", category = "Work", weeklyTargetDays = 5, targetDays = 30, toneIndex = 0)
        val h2 = HabitEntity(id = "hab-2", title = if (isArabic) "قراءة وتأمل يومي" else "Daily reading & reflection", category = "Learning", weeklyTargetDays = 7, targetDays = 30, toneIndex = 1)
        val h3 = HabitEntity(id = "hab-3", title = if (isArabic) "مشي مسائي وتمدد" else "Evening walk & stretching", category = "Health", weeklyTargetDays = 5, targetDays = 21, toneIndex = 2)

        db.withTransaction {
            planningDao.upsertProject(p1)
            taskDao.upsertAll(listOf(t1, t2, t3))
            taskDao.upsertSubtasks(
                listOf(
                    SubtaskEntity(parentTaskId = t1.id, title = if (isArabic) "فرز المهام العاجلة والمهمة" else "Audit weekly priorities & deadlines", subtitle = if (isArabic) "تحديد الأهداف عالية الأثر" else "Verify high-impact milestones", toneIndex = 0, isCompleted = true),
                    SubtaskEntity(parentTaskId = t1.id, title = if (isArabic) "حجز وقت للتركيز الصباحي" else "Schedule deep work time blocks", subtitle = if (isArabic) "حماية ساعات التركيز الأولى" else "Protect morning focus hours", toneIndex = 1, isCompleted = false),
                    SubtaskEntity(parentTaskId = t1.id, title = if (isArabic) "تأكيد النسخ الاحتياطي المحلي" else "Confirm local offline backup", subtitle = if (isArabic) "الاطمئنان على حفظ البيانات" else "Verify local backup status", toneIndex = 2, isCompleted = false)
                )
            )
            habitDao.upsertHabits(listOf(h1, h2, h3))
            habitDao.upsertLogs(
                listOf(
                    HabitLogEntity(habitId = h1.id, epochDay = today - 2),
                    HabitLogEntity(habitId = h1.id, epochDay = today - 1),
                    HabitLogEntity(habitId = h1.id, epochDay = today),
                    HabitLogEntity(habitId = h2.id, epochDay = today - 1),
                    HabitLogEntity(habitId = h2.id, epochDay = today)
                )
            )
            calendarDao.upsertAll(
                listOf(
                    CalendarEventEntity(title = if (isArabic) "تخطيط الأسبوع الهادئ" else "Weekly Planning Sync", moduleLabel = "Work", location = if (isArabic) "المكتب · محلي" else "Home Desk · Local", epochDay = today, startHour = 9, durationMinutes = 90, timeDisplay = "09:00 · 90m", toneIndex = 0),
                    CalendarEventEntity(title = if (isArabic) "جلسة عمل عميق بدون مقاطعة" else "Deep Work Block", moduleLabel = "Focus", location = if (isArabic) "منطقة هادئة" else "Quiet Zone", epochDay = today, startHour = 11, durationMinutes = 60, timeDisplay = "11:00 · 60m", toneIndex = 1),
                    CalendarEventEntity(title = if (isArabic) "مشي مسائي وتجديد نشاط" else "Evening Walk & Reset", moduleLabel = "Health", location = if (isArabic) "ممشى الحديقة" else "Park Track", epochDay = today, startHour = 17, durationMinutes = 45, timeDisplay = "17:00 · 45m", toneIndex = 2)
                )
            )
            planningDao.upsertGoal(GoalEntity(title = if (isArabic) "إتمام 12 كتاباً أو دورة هذا العام" else "Complete 12 Deep Learning Milestones", lifeArea = "Learning", currentValue = 5, targetValue = 12, unitLabel = if (isArabic) "إنجازات" else "milestones"))
            planningDao.upsertRoutine(RoutineEntity(title = if (isArabic) "روتين الوضوح الصباحي" else "Morning Clarity Routine", scheduleHint = if (isArabic) "يومي · 07:00" else "Daily · 07:00", stepsJson = if (isArabic) "شرب الماء والتمدد|مراجعة أولويات اليوم|قراءة هادئة 15 دقيقة|بدء أول جلسة تركيز" else "Hydrate & stretch|Review Today priorities|15m quiet reading|Start first deep block", completedMask = 1))
            knowledgeDao.upsertNote(NoteEntity(title = if (isArabic) "دليل المراجعة الأسبوعية" else "Weekly Review Playbook", content = if (isArabic) "اربط الإنجازات النشطة مع [[مساحة وتيرة الشخصية]] وراجع [[روتين الوضوح الصباحي]] كل جمعة." else "Link active milestones to [[Wateera LifeOS]] and review [[Morning Clarity Routine]] every Friday.", backlinksCsv = if (isArabic) "مساحة وتيرة الشخصية,روتين الوضوح الصباحي" else "Wateera LifeOS,Morning Clarity Routine", lifeArea = "Learning", isPinned = true))
            knowledgeDao.upsertResource(ResourceEntity(title = if (isArabic) "دليل الإنتاجية الهادئة وتنظيم الوقت" else "Calm Productivity & Time-Blocking Guide", url = "https://developer.android.com/develop/ui/compose", type = "ARTICLE", status = "IN_PROGRESS"))
            financeDao.upsertTransaction(FinanceTransactionEntity(title = if (isArabic) "مخصص الادخار الشهري" else "Monthly Savings Allocation", amountMinorUnits = 250000L, isIncome = true, category = "Savings", epochDay = today))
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
            habitDao.upsertHabit(habit.copy(updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "HABIT", entityId = habit.id, operation = "UPSERT"))
        }
    }

    override suspend fun toggleToday(habitId: String) = toggleOnDate(habitId, LocalDate.now().toEpochDay())

    override suspend fun toggleOnDate(habitId: String, epochDay: Long) {
        val today = epochDay
        db.withTransaction {
            if (habitDao.hasLog(habitId, today) > 0) habitDao.deleteLog(habitId, today)
            else habitDao.upsertLog(HabitLogEntity(habitId = habitId, epochDay = today))
            syncDao.enqueue(SyncOperationEntity(entityType = "HABIT_LOG", entityId = "$habitId:$today", operation = "UPSERT"))
        }
    }

    override suspend fun deleteHabit(habitId: String) {
        db.withTransaction {
            habitDao.softDeleteHabit(habitId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "HABIT", entityId = habitId, operation = "DELETE"))
        }
    }
}

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val calendarDao: CalendarDao,
    private val syncDao: SyncDao
) : CalendarRepository {
    override fun observeEvents(): Flow<List<CalendarEventEntity>> = calendarDao.observeEvents()

    override suspend fun saveEvent(event: CalendarEventEntity) {
        db.withTransaction {
            calendarDao.upsert(event)
            syncDao.enqueue(SyncOperationEntity(entityType = "EVENT", entityId = event.id, operation = "UPSERT"))
        }
    }

    override suspend fun savePulledEvents(events: List<CalendarEventEntity>) {
        if (events.isNotEmpty()) calendarDao.upsertAll(events)
    }

    override suspend fun deleteEvent(eventId: String) {
        db.withTransaction {
            calendarDao.softDelete(eventId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "EVENT", entityId = eventId, operation = "DELETE"))
        }
    }
}

@Singleton
class PlanningRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val planningDao: PlanningDao,
    private val syncDao: SyncDao
) : PlanningRepository {
    override fun observeProjects(): Flow<List<ProjectEntity>> = planningDao.observeProjects()
    override fun observeGoals(): Flow<List<GoalEntity>> = planningDao.observeGoals()
    override fun observeRoutines(): Flow<List<RoutineEntity>> = planningDao.observeRoutines()

    override suspend fun saveProject(name: String, description: String, lifeArea: String) {
        if (name.isBlank()) return
        val p = ProjectEntity(name = name.trim(), description = description.trim(), lifeArea = lifeArea)
        db.withTransaction {
            planningDao.upsertProject(p)
            syncDao.enqueue(SyncOperationEntity(entityType = "PROJECT", entityId = p.id, operation = "UPSERT"))
        }
    }

    override suspend fun advanceProject(project: ProjectEntity) {
        val next = if (project.manualProgressPercent >= 100) 0 else (project.manualProgressPercent + 20).coerceAtMost(100)
        planningDao.upsertProject(project.copy(manualProgressPercent = next, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun deleteProject(id: String) = planningDao.softDeleteProject(id, System.currentTimeMillis())

    override suspend fun saveGoal(title: String, targetValue: Int, unit: String) {
        if (title.isBlank()) return
        val g = GoalEntity(title = title.trim(), targetValue = targetValue.coerceAtLeast(1), unitLabel = unit.ifBlank { "units" })
        db.withTransaction {
            planningDao.upsertGoal(g)
            syncDao.enqueue(SyncOperationEntity(entityType = "GOAL", entityId = g.id, operation = "UPSERT"))
        }
    }

    override suspend fun adjustGoal(goal: GoalEntity, delta: Int) {
        val next = (goal.currentValue + delta).coerceIn(0, goal.targetValue)
        planningDao.upsertGoal(goal.copy(currentValue = next, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun deleteGoal(id: String) = planningDao.softDeleteGoal(id, System.currentTimeMillis())

    override suspend fun saveRoutine(title: String, stepsPipeSeparated: String) {
        if (title.isBlank()) return
        val r = RoutineEntity(title = title.trim(), stepsJson = stepsPipeSeparated.ifBlank { "Step 1|Step 2|Step 3" })
        planningDao.upsertRoutine(r)
    }

    override suspend fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int) {
        val mask = routine.completedMask xor (1 shl stepIndex)
        planningDao.upsertRoutine(routine.copy(completedMask = mask, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun resetRoutine(routine: RoutineEntity) {
        planningDao.upsertRoutine(routine.copy(completedMask = 0, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun deleteRoutine(id: String) = planningDao.softDeleteRoutine(id, System.currentTimeMillis())
}

@Singleton
class KnowledgeRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val knowledgeDao: KnowledgeDao,
    private val syncDao: SyncDao
) : KnowledgeRepository {
    override fun observeNotes(): Flow<List<NoteEntity>> = knowledgeDao.observeNotes()
    override fun observeResources(): Flow<List<ResourceEntity>> = knowledgeDao.observeResources()

    override suspend fun saveNote(title: String, content: String, lifeArea: String) {
        if (title.isBlank()) return
        val links = DomainCalculators.extractBacklinks(content).joinToString(",")
        val n = NoteEntity(title = title.trim(), content = content.trim(), backlinksCsv = links, lifeArea = lifeArea)
        db.withTransaction {
            knowledgeDao.upsertNote(n)
            syncDao.enqueue(SyncOperationEntity(entityType = "NOTE", entityId = n.id, operation = "UPSERT"))
        }
    }

    override suspend fun updateNote(existing: NoteEntity, title: String, content: String) {
        val links = DomainCalculators.extractBacklinks(content).joinToString(",")
        val updated = existing.copy(
            title = title.trim().ifBlank { existing.title },
            content = content.trim(),
            backlinksCsv = links,
            revisionCount = existing.revisionCount + 1,
            updatedAtUtc = System.currentTimeMillis()
        )
        knowledgeDao.upsertNote(updated)
    }

    override suspend fun togglePinNote(existing: NoteEntity) {
        knowledgeDao.upsertNote(existing.copy(isPinned = !existing.isPinned, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun deleteNote(id: String) = knowledgeDao.softDeleteNote(id, System.currentTimeMillis())

    override suspend fun saveResource(title: String, url: String, type: String) {
        if (title.isBlank()) return
        knowledgeDao.upsertResource(ResourceEntity(title = title.trim(), url = url.trim(), type = type.ifBlank { "ARTICLE" }))
    }

    override suspend fun cycleResourceStatus(resource: ResourceEntity) {
        val next = when (resource.status) {
            "TO_READ" -> "IN_PROGRESS"
            "IN_PROGRESS" -> "COMPLETED"
            "COMPLETED" -> "REFERENCE"
            else -> "TO_READ"
        }
        knowledgeDao.upsertResource(resource.copy(status = next, updatedAtUtc = System.currentTimeMillis()))
    }

    override suspend fun deleteResource(id: String) = knowledgeDao.softDeleteResource(id, System.currentTimeMillis())
}

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val financeDao: FinanceDao
) : FinanceRepository {
    override fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = financeDao.observeTransactions()

    override suspend fun saveTransaction(title: String, minorUnits: Long, isIncome: Boolean, category: String) {
        if (title.isBlank() || minorUnits <= 0L) return
        financeDao.upsertTransaction(
            FinanceTransactionEntity(
                title = title.trim(),
                amountMinorUnits = minorUnits,
                isIncome = isIncome,
                category = category.ifBlank { "General" },
                epochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    override suspend fun deleteTransaction(id: String) = financeDao.softDeleteTransaction(id, System.currentTimeMillis())

    override suspend fun exportCsv(): String {
        val list = financeDao.observeTransactions().first()
        val sb = StringBuilder("id,title,type,amount,currency,category,epochDay\n")
        list.forEach {
            val type = if (it.isIncome) "INCOME" else "EXPENSE"
            val amt = DomainCalculators.formatMinorUnits(it.amountMinorUnits, it.currencyCode)
            val safeTitle = it.title.replace(",", " ").replace("\n", " ")
            sb.append("${it.id},$safeTitle,$type,$amt,${it.currencyCode},${it.category},${it.epochDay}\n")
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
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    override fun observePendingSyncCount(): Flow<Int> = syncDao.observePendingCount()

    override suspend fun exportFullBackupJson(): String {
        val snapshot = WateeraBackupV3(
            tasks = taskDao.observeActive().first() + taskDao.observeArchived().first(),
            subtasks = taskDao.getAllSubtasks(),
            habits = habitDao.observeHabits().first(),
            habitLogs = habitDao.observeAllLogs().first(),
            events = calendarDao.observeEvents().first(),
            projects = planningDao.observeProjects().first(),
            goals = planningDao.observeGoals().first(),
            routines = planningDao.observeRoutines().first(),
            notes = knowledgeDao.observeNotes().first(),
            resources = knowledgeDao.observeResources().first(),
            finance = financeDao.observeTransactions().first()
        )
        return json.encodeToString(snapshot)
    }

    override suspend fun restoreFromBackupJson(jsonText: String): Boolean = runCatching {
        val snapshot = json.decodeFromString<WateeraBackupV3>(jsonText)
        db.withTransaction {
            if (snapshot.tasks.isNotEmpty()) taskDao.upsertAll(snapshot.tasks)
            if (snapshot.habits.isNotEmpty()) habitDao.upsertHabits(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) habitDao.upsertLogs(snapshot.habitLogs)
            if (snapshot.events.isNotEmpty()) calendarDao.upsertAll(snapshot.events)
            if (snapshot.projects.isNotEmpty()) planningDao.upsertProjects(snapshot.projects)
            if (snapshot.goals.isNotEmpty()) planningDao.upsertGoals(snapshot.goals)
            if (snapshot.routines.isNotEmpty()) planningDao.upsertRoutines(snapshot.routines)
            if (snapshot.notes.isNotEmpty()) knowledgeDao.upsertNotes(snapshot.notes)
            if (snapshot.resources.isNotEmpty()) knowledgeDao.upsertResources(snapshot.resources)
            if (snapshot.finance.isNotEmpty()) financeDao.upsertTransactions(snapshot.finance)
        }
        true
    }.getOrDefault(false)

    override suspend fun markQueueSynced() = syncDao.clearQueue()
}
