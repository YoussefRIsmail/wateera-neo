package com.wateera.app.data.repository

import androidx.room.withTransaction
import com.wateera.app.core.database.*
import com.wateera.app.core.util.DomainCalculators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WateeraBackupPayload(
    val schemaVersion: Int = 2,
    val exportedAtUtc: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val habits: List<HabitEntity>,
    val events: List<CalendarEventEntity>,
    val notes: List<NoteEntity>,
    val projects: List<ProjectEntity>,
    val financeTransactions: List<FinanceTransactionEntity>
)

@Singleton
class WateeraRepository @Inject constructor(
    private val db: WateeraDatabase,
    private val dao: WateeraDao
) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }

    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeActiveTasks()
    fun observeTask(id: String): Flow<TaskEntity?> = dao.observeTaskById(id)
    fun observeSubtasks(taskId: String): Flow<List<SubtaskEntity>> = dao.observeSubtasks(taskId)
    fun observeHabits(): Flow<List<HabitEntity>> = dao.observeActiveHabits()
    fun observeEvents(): Flow<List<CalendarEventEntity>> = dao.observeEvents()
    fun observeNotes(): Flow<List<NoteEntity>> = dao.observeNotes()
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = dao.observeFinanceTransactions()

    suspend fun saveTask(task: TaskEntity) {
        dao.upsertTask(task.copy(updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun addSubtask(parentTaskId: String, title: String, subtitle: String, toneIndex: Int) {
        if (title.isBlank()) return
        dao.upsertSubtask(
            SubtaskEntity(
                parentTaskId = parentTaskId,
                title = title.trim(),
                subtitle = subtitle.trim(),
                toneIndex = toneIndex
            )
        )
    }

    suspend fun toggleTask(taskId: String, currentlyCompleted: Boolean) {
        dao.setTaskCompleted(taskId, !currentlyCompleted, System.currentTimeMillis())
    }

    suspend fun toggleTaskFavorite(taskId: String, currentlyFavorite: Boolean) {
        dao.setTaskFavorite(taskId, !currentlyFavorite, System.currentTimeMillis())
    }

    suspend fun softDeleteTask(taskId: String) {
        dao.softDeleteTask(taskId, System.currentTimeMillis())
    }

    suspend fun restoreTask(taskId: String) {
        dao.restoreTask(taskId, System.currentTimeMillis())
    }

    suspend fun toggleSubtask(subtaskId: String, currentlyCompleted: Boolean) {
        dao.setSubtaskCompleted(subtaskId, !currentlyCompleted)
    }

    suspend fun saveHabit(habit: HabitEntity) {
        dao.upsertHabit(habit.copy(updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun toggleHabitToday(habit: HabitEntity) {
        val today = LocalDate.now().toEpochDay()
        val alreadyDoneToday = habit.completedTodayEpochDay == today
        val newStreak = if (alreadyDoneToday) (habit.currentStreak - 1).coerceAtLeast(0) else habit.currentStreak + 1
        dao.upsertHabit(
            habit.copy(
                completedTodayEpochDay = if (alreadyDoneToday) null else today,
                currentStreak = newStreak,
                bestStreak = maxOf(habit.bestStreak, newStreak),
                updatedAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveEvent(event: CalendarEventEntity) {
        dao.upsertEvent(event)
    }

    suspend fun saveNote(title: String, content: String, lifeArea: String = "Learning") {
        val links = DomainCalculators.extractBacklinks(content)
        dao.upsertNote(
            NoteEntity(
                title = title.trim(),
                content = content.trim(),
                backlinksCsv = links.joinToString(","),
                lifeArea = lifeArea,
                updatedAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveProject(name: String, description: String, lifeArea: String = "Work", progress: Int = 10) {
        dao.upsertProject(
            ProjectEntity(
                name = name.trim(),
                description = description.trim(),
                lifeArea = lifeArea,
                progressPercent = progress.coerceIn(0, 100),
                updatedAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun advanceProjectProgress(project: ProjectEntity) {
        val next = if (project.progressPercent >= 100) 0 else (project.progressPercent + 20).coerceAtMost(100)
        dao.upsertProject(project.copy(progressPercent = next, updatedAtUtc = System.currentTimeMillis()))
    }

    suspend fun saveTransaction(title: String, amountMinorUnits: Long, isIncome: Boolean, category: String = "General") {
        dao.upsertTransaction(
            FinanceTransactionEntity(
                title = title.trim(),
                amountMinorUnits = amountMinorUnits,
                isIncome = isIncome,
                category = category,
                epochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun exportBackupJson(): String {
        val payload = WateeraBackupPayload(
            tasks = dao.observeActiveTasks().first(),
            habits = dao.observeActiveHabits().first(),
            events = dao.observeEvents().first(),
            notes = dao.observeNotes().first(),
            projects = dao.observeProjects().first(),
            financeTransactions = dao.observeFinanceTransactions().first()
        )
        return json.encodeToString(payload)
    }

    suspend fun ensureStarterTemplatesIfEmpty() {
        if (dao.countTasks() > 0) return
        val today = LocalDate.now().toEpochDay()
        db.withTransaction {
            val heroTask = TaskEntity(
                id = "starter-schema-review",
                title = "مراجعة هيكل قاعدة البيانات المحلية وتعديل المخططات",
                notes = "التحقق من الفهارس وعلاقات المفاتيح الأجنبية ودعم RTL.",
                lifeArea = "المشاريع والمهام",
                priority = PriorityLevel.HIGH.name,
                status = ItemStatus.IN_PROGRESS.name,
                dueEpochDay = today + 1,
                dueTimeLabel = "14:00",
                recurrenceLabel = "أسبوعي (أيام العمل)",
                reminderLabel = "قبل 30 دقيقة",
                locationLabel = "المكتب الرئيسي"
            )
            dao.upsertTask(heroTask)
            dao.upsertTask(
                TaskEntity(
                    title = "Review Q1 engineering roadmap",
                    lifeArea = "Work",
                    priority = PriorityLevel.HIGH.name,
                    dueEpochDay = today,
                    dueTimeLabel = "11:00"
                )
            )
            dao.upsertTask(
                TaskEntity(
                    title = "Quarterly tax reserve calculation",
                    lifeArea = "Finance",
                    priority = PriorityLevel.MEDIUM.name,
                    dueEpochDay = today,
                    dueTimeLabel = "14:00",
                    isCompleted = true
                )
            )
            dao.upsertSubtasks(
                listOf(
                    SubtaskEntity(
                        parentTaskId = heroTask.id,
                        title = "تدقيق ملفات ترحيل قاعدة بيانات Room",
                        subtitle = "التحقق من صحة الفهارس وعلاقات المفاتيح الأجنبية",
                        toneIndex = 0
                    ),
                    SubtaskEntity(
                        parentTaskId = heroTask.id,
                        title = "اختبار أداء استعلامات القوائم الضخمة",
                        subtitle = "معدل 60 إطاراً في الثانية على الأجهزة المتوسطة",
                        toneIndex = 1
                    ),
                    SubtaskEntity(
                        parentTaskId = heroTask.id,
                        title = "مراجعة توافق نمط RTL مع اللغة العربية",
                        subtitle = "فحص محاذاة العناصر واتجاه التنقل في الواجهة",
                        toneIndex = 2
                    )
                )
            )
            dao.upsertHabit(
                HabitEntity(
                    title = "Deep work session",
                    category = "Engineering",
                    weeklyTargetDays = 5,
                    currentStreak = 4,
                    targetDays = 14,
                    toneIndex = 0
                )
            )
            dao.upsertHabit(
                HabitEntity(
                    title = "Arabic reading practice",
                    category = "Creative skills",
                    weeklyTargetDays = 7,
                    currentStreak = 12,
                    targetDays = 30,
                    toneIndex = 1,
                    completedTodayEpochDay = today
                )
            )
            dao.upsertHabit(
                HabitEntity(
                    title = "Evening walk and stretching",
                    category = "Health & fitness",
                    weeklyTargetDays = 4,
                    currentStreak = 2,
                    targetDays = 7,
                    toneIndex = 2
                )
            )
            dao.upsertEvents(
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
                        startHour = 11,
                        durationMinutes = 60,
                        timeDisplay = "11:00 AM · 1h · Remote",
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
            dao.upsertNote(
                NoteEntity(
                    title = "Wateera Architecture Principles",
                    content = "Offline-first Room database linked with [[Daily Momentum]] and [[Biometric Security]].",
                    backlinksCsv = "Daily Momentum,Biometric Security",
                    lifeArea = "Work",
                    isPinned = true
                )
            )
            dao.upsertProject(
                ProjectEntity(
                    name = "Wateera Android v1.1 Release",
                    description = "Tactile Outlined UI + Room v2 + Biometric Lock",
                    lifeArea = "Work",
                    progressPercent = 80,
                    toneIndex = 0
                )
            )
        }
    }
}
