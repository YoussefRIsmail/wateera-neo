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
    val finance: List<FinanceTransactionEntity> = emptyList(),
    val preferences: Map<String, String> = emptyMap()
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
        db.withTransaction {
            taskDao.setFavorite(taskId, !current, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "TASK", entityId = taskId, operation = "UPSERT"))
        }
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
        val sub = SubtaskEntity(parentTaskId = taskId, title = title.trim(), subtitle = subtitle.trim(), toneIndex = toneIndex)
        db.withTransaction {
            taskDao.upsertSubtask(sub)
            syncDao.enqueue(SyncOperationEntity(entityType = "SUBTASK", entityId = sub.id, operation = "UPSERT"))
        }
    }

    override suspend fun toggleSubtask(subtaskId: String, current: Boolean) {
        db.withTransaction {
            taskDao.setSubtaskCompleted(subtaskId, !current)
            syncDao.enqueue(SyncOperationEntity(entityType = "SUBTASK", entityId = subtaskId, operation = "UPSERT"))
        }
    }

    override suspend fun deleteSubtask(subtaskId: String) {
        db.withTransaction {
            taskDao.deleteSubtask(subtaskId)
            syncDao.enqueue(SyncOperationEntity(entityType = "SUBTASK", entityId = subtaskId, operation = "DELETE"))
        }
    }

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
                    CalendarEventEntity(title = if (isArabic) "تخطيط الأسبوع الهادئ" else "Weekly Planning Sync", moduleLabel = "Work", location = if (isArabic) "المكتب · محلي" else "Home Desk · Local", epochDay = today, startHour = 9, durationMinutes = 90, timeDisplay = if (isArabic) "09:00 · 90 د" else "09:00 · 90m", toneIndex = 0),
                    CalendarEventEntity(title = if (isArabic) "جلسة عمل عميق بدون مقاطعة" else "Deep Work Block", moduleLabel = "Focus", location = if (isArabic) "منطقة هادئة" else "Quiet Zone", epochDay = today, startHour = 11, durationMinutes = 60, timeDisplay = if (isArabic) "11:00 · 60 د" else "11:00 · 60m", toneIndex = 1),
                    CalendarEventEntity(title = if (isArabic) "مشي مسائي وتجديد نشاط" else "Evening Walk & Reset", moduleLabel = "Health", location = if (isArabic) "ممشى الحديقة" else "Park Track", epochDay = today, startHour = 17, durationMinutes = 45, timeDisplay = if (isArabic) "17:00 · 45 د" else "17:00 · 45m", toneIndex = 2)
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
        if (events.isEmpty()) return
        db.withTransaction {
            val allExisting = calendarDao.getAllIncludingDeleted()
            val deletedIds = mutableSetOf<String>()
            val deletedRawIds = mutableSetOf<String>()
            val activeIdByRawId = mutableMapOf<String, String>()
            allExisting.forEach { row ->
                if (row.id.startsWith("gcal_")) {
                    val raw = extractGoogleRawId(row.id)
                    if (row.deletedAtUtc != null) {
                        deletedIds.add(row.id)
                        if (raw.isNotBlank()) deletedRawIds.add(raw)
                    } else if (raw.isNotBlank()) {
                        activeIdByRawId[raw] = row.id
                    }
                }
            }
            val safeToUpsert = events.mapNotNull { ev ->
                val raw = extractGoogleRawId(ev.id)
                if (ev.id in deletedIds || (raw.isNotBlank() && raw in deletedRawIds)) {
                    null
                } else {
                    val mappedId = if (raw.isNotBlank()) activeIdByRawId[raw] ?: ev.id else ev.id
                    ev.copy(id = mappedId, deletedAtUtc = null)
                }
            }
            if (safeToUpsert.isNotEmpty()) {
                calendarDao.upsertAll(safeToUpsert)
            }
        }
    }

    override suspend fun markLocalEventSyncedToGoogle(localEvent: CalendarEventEntity, googleRawId: String) {
        if (googleRawId.isBlank()) return
        val syncedId = "gcal_primary_$googleRawId"
        db.withTransaction {
            if (localEvent.id != syncedId) {
                calendarDao.purge(localEvent.id)
            }
            calendarDao.upsert(localEvent.copy(id = syncedId, moduleLabel = "Google Calendar", deletedAtUtc = null))
            syncDao.enqueue(SyncOperationEntity(entityType = "EVENT", entityId = syncedId, operation = "UPSERT"))
        }
    }

    override suspend fun deleteEvent(eventId: String) {
        db.withTransaction {
            calendarDao.softDelete(eventId, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "EVENT", entityId = eventId, operation = "DELETE"))
        }
    }

    companion object {
        fun extractGoogleRawId(id: String): String {
            if (!id.startsWith("gcal_")) return ""
            val sep = id.indexOf('_', startIndex = 5)
            return if (sep > 5 && sep + 1 < id.length) id.substring(sep + 1) else id.removePrefix("gcal_")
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

    override suspend fun updateProject(project: ProjectEntity, name: String, description: String, lifeArea: String, progressPercent: Int) {
        if (name.isBlank()) return
        val updated = project.copy(
            name = name.trim(),
            description = description.trim(),
            lifeArea = lifeArea.ifBlank { project.lifeArea },
            manualProgressPercent = progressPercent.coerceIn(0, 100),
            updatedAtUtc = System.currentTimeMillis()
        )
        db.withTransaction {
            planningDao.upsertProject(updated)
            syncDao.enqueue(SyncOperationEntity(entityType = "PROJECT", entityId = updated.id, operation = "UPSERT"))
        }
    }

    override suspend fun advanceProject(project: ProjectEntity) {
        val next = if (project.manualProgressPercent >= 100) 0 else (project.manualProgressPercent + 20).coerceAtMost(100)
        db.withTransaction {
            planningDao.upsertProject(project.copy(manualProgressPercent = next, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "PROJECT", entityId = project.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteProject(id: String) {
        db.withTransaction {
            planningDao.softDeleteProject(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "PROJECT", entityId = id, operation = "DELETE"))
        }
    }

    override suspend fun saveGoal(title: String, targetValue: Int, unit: String) {
        if (title.isBlank()) return
        val g = GoalEntity(title = title.trim(), targetValue = targetValue.coerceAtLeast(1), unitLabel = unit.ifBlank { "units" })
        db.withTransaction {
            planningDao.upsertGoal(g)
            syncDao.enqueue(SyncOperationEntity(entityType = "GOAL", entityId = g.id, operation = "UPSERT"))
        }
    }

    override suspend fun updateGoal(goal: GoalEntity, title: String, targetValue: Int, unit: String, lifeArea: String) {
        if (title.isBlank()) return
        val safeTarget = targetValue.coerceAtLeast(1)
        val updated = goal.copy(
            title = title.trim(),
            targetValue = safeTarget,
            currentValue = goal.currentValue.coerceIn(0, safeTarget),
            unitLabel = unit.ifBlank { goal.unitLabel },
            lifeArea = lifeArea.ifBlank { goal.lifeArea },
            updatedAtUtc = System.currentTimeMillis()
        )
        db.withTransaction {
            planningDao.upsertGoal(updated)
            syncDao.enqueue(SyncOperationEntity(entityType = "GOAL", entityId = updated.id, operation = "UPSERT"))
        }
    }

    override suspend fun adjustGoal(goal: GoalEntity, delta: Int) {
        val next = (goal.currentValue + delta).coerceIn(0, goal.targetValue)
        db.withTransaction {
            planningDao.upsertGoal(goal.copy(currentValue = next, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "GOAL", entityId = goal.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteGoal(id: String) {
        db.withTransaction {
            planningDao.softDeleteGoal(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "GOAL", entityId = id, operation = "DELETE"))
        }
    }

    override suspend fun saveRoutine(title: String, stepsPipeSeparated: String, scheduleHint: String) {
        if (title.isBlank()) return
        val r = RoutineEntity(
            title = title.trim(),
            scheduleHint = scheduleHint.trim().ifBlank { "Daily" },
            stepsJson = stepsPipeSeparated.trim().ifBlank { "Step 1|Step 2|Step 3" }
        )
        db.withTransaction {
            planningDao.upsertRoutine(r)
            syncDao.enqueue(SyncOperationEntity(entityType = "ROUTINE", entityId = r.id, operation = "UPSERT"))
        }
    }

    override suspend fun updateRoutine(routine: RoutineEntity, title: String, stepsPipeSeparated: String, scheduleHint: String) {
        if (title.isBlank()) return
        val updated = routine.copy(
            title = title.trim(),
            scheduleHint = scheduleHint.trim().ifBlank { routine.scheduleHint },
            stepsJson = stepsPipeSeparated.trim().ifBlank { routine.stepsJson },
            updatedAtUtc = System.currentTimeMillis()
        )
        db.withTransaction {
            planningDao.upsertRoutine(updated)
            syncDao.enqueue(SyncOperationEntity(entityType = "ROUTINE", entityId = updated.id, operation = "UPSERT"))
        }
    }

    override suspend fun toggleRoutineStep(routine: RoutineEntity, stepIndex: Int) {
        val mask = routine.completedMask xor (1 shl stepIndex)
        db.withTransaction {
            planningDao.upsertRoutine(routine.copy(completedMask = mask, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "ROUTINE", entityId = routine.id, operation = "UPSERT"))
        }
    }

    override suspend fun resetRoutine(routine: RoutineEntity) {
        db.withTransaction {
            planningDao.upsertRoutine(routine.copy(completedMask = 0, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "ROUTINE", entityId = routine.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteRoutine(id: String) {
        db.withTransaction {
            planningDao.softDeleteRoutine(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "ROUTINE", entityId = id, operation = "DELETE"))
        }
    }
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
        db.withTransaction {
            knowledgeDao.upsertNote(updated)
            syncDao.enqueue(SyncOperationEntity(entityType = "NOTE", entityId = updated.id, operation = "UPSERT"))
        }
    }

    override suspend fun togglePinNote(existing: NoteEntity) {
        db.withTransaction {
            knowledgeDao.upsertNote(existing.copy(isPinned = !existing.isPinned, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "NOTE", entityId = existing.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteNote(id: String) {
        db.withTransaction {
            knowledgeDao.softDeleteNote(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "NOTE", entityId = id, operation = "DELETE"))
        }
    }

    override suspend fun saveResource(title: String, url: String, type: String) {
        if (title.isBlank()) return
        val res = ResourceEntity(title = title.trim(), url = url.trim(), type = type.ifBlank { "ARTICLE" })
        db.withTransaction {
            knowledgeDao.upsertResource(res)
            syncDao.enqueue(SyncOperationEntity(entityType = "RESOURCE", entityId = res.id, operation = "UPSERT"))
        }
    }

    override suspend fun cycleResourceStatus(resource: ResourceEntity) {
        val next = when (resource.status) {
            "TO_READ" -> "IN_PROGRESS"
            "IN_PROGRESS" -> "COMPLETED"
            "COMPLETED" -> "REFERENCE"
            else -> "TO_READ"
        }
        db.withTransaction {
            knowledgeDao.upsertResource(resource.copy(status = next, updatedAtUtc = System.currentTimeMillis()))
            syncDao.enqueue(SyncOperationEntity(entityType = "RESOURCE", entityId = resource.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteResource(id: String) {
        db.withTransaction {
            knowledgeDao.softDeleteResource(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "RESOURCE", entityId = id, operation = "DELETE"))
        }
    }
}

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val db: WateeraDatabase,
    private val financeDao: FinanceDao,
    private val syncDao: SyncDao
) : FinanceRepository {
    override fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = financeDao.observeTransactions()

    override suspend fun saveTransaction(title: String, minorUnits: Long, isIncome: Boolean, category: String) {
        if (title.isBlank() || minorUnits <= 0L) return
        val tx = FinanceTransactionEntity(
            title = title.trim(),
            amountMinorUnits = minorUnits,
            isIncome = isIncome,
            category = category.ifBlank { "General" },
            epochDay = LocalDate.now().toEpochDay()
        )
        db.withTransaction {
            financeDao.upsertTransaction(tx)
            syncDao.enqueue(SyncOperationEntity(entityType = "FINANCE", entityId = tx.id, operation = "UPSERT"))
        }
    }

    override suspend fun deleteTransaction(id: String) {
        db.withTransaction {
            financeDao.softDeleteTransaction(id, System.currentTimeMillis())
            syncDao.enqueue(SyncOperationEntity(entityType = "FINANCE", entityId = id, operation = "DELETE"))
        }
    }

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
    private val syncDao: SyncDao,
    private val prefsStore: UserPreferencesStore
) : BackupSyncRepository {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    override fun observePendingSyncCount(): Flow<Int> = syncDao.observePendingCount()

    override suspend fun exportFullBackupJson(): String {
        val activeAndArchivedTasks = taskDao.observeActive().first() + taskDao.observeArchived().first()
        val validTaskIds = activeAndArchivedTasks.map { it.id }.toSet()
        val activeHabits = habitDao.observeHabits().first()
        val validHabitIds = activeHabits.map { it.id }.toSet()
        val snapshot = WateeraBackupV3(
            tasks = activeAndArchivedTasks,
            subtasks = taskDao.getAllSubtasks().filter { it.parentTaskId in validTaskIds },
            habits = activeHabits,
            habitLogs = habitDao.observeAllLogs().first().filter { it.habitId in validHabitIds },
            events = calendarDao.observeEvents().first(),
            projects = planningDao.observeProjects().first(),
            goals = planningDao.observeGoals().first(),
            routines = planningDao.observeRoutines().first(),
            notes = knowledgeDao.observeNotes().first(),
            resources = knowledgeDao.observeResources().first(),
            finance = financeDao.observeTransactions().first(),
            preferences = prefsStore.exportBackupPrefsMap()
        )
        return json.encodeToString(snapshot)
    }

    override suspend fun restoreFromBackupJson(jsonText: String): Boolean = runCatching {
        val snapshot = json.decodeFromString<WateeraBackupV3>(jsonText)
        val validTaskIds = snapshot.tasks.map { it.id }.toSet()
        val validHabitIds = snapshot.habits.map { it.id }.toSet()
        val safeSubtasks = snapshot.subtasks.filter { it.parentTaskId in validTaskIds }
        val safeHabitLogs = snapshot.habitLogs.filter { it.habitId in validHabitIds }
        db.withTransaction {
            if (snapshot.tasks.isNotEmpty()) taskDao.upsertAll(snapshot.tasks)
            if (safeSubtasks.isNotEmpty()) taskDao.upsertSubtasks(safeSubtasks)
            if (snapshot.habits.isNotEmpty()) habitDao.upsertHabits(snapshot.habits)
            if (safeHabitLogs.isNotEmpty()) habitDao.upsertLogs(safeHabitLogs)
            if (snapshot.events.isNotEmpty()) calendarDao.upsertAll(snapshot.events)
            if (snapshot.projects.isNotEmpty()) planningDao.upsertProjects(snapshot.projects)
            if (snapshot.goals.isNotEmpty()) planningDao.upsertGoals(snapshot.goals)
            if (snapshot.routines.isNotEmpty()) planningDao.upsertRoutines(snapshot.routines)
            if (snapshot.notes.isNotEmpty()) knowledgeDao.upsertNotes(snapshot.notes)
            if (snapshot.resources.isNotEmpty()) knowledgeDao.upsertResources(snapshot.resources)
            if (snapshot.finance.isNotEmpty()) financeDao.upsertTransactions(snapshot.finance)
        }
        if (snapshot.preferences.isNotEmpty()) {
            prefsStore.restoreBackupPrefsMap(snapshot.preferences)
        }
        true
    }.getOrDefault(false)

    override suspend fun markQueueSynced() = syncDao.clearQueue()
}
