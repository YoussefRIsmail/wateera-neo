package com.wateera.app.data.repository

import androidx.compose.runtime.Immutable
import com.wateera.app.data.local.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class TrashItemUi(
    val entityType: String, // TASK, HABIT, EVENT, PROJECT, GOAL, ROUTINE, NOTE, RESOURCE, FINANCE
    val id: String,
    val title: String,
    val subtitle: String,
    val deletedAtUtc: Long
)

@Singleton
class TrashUndoCoordinator @Inject constructor(
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val calendarDao: CalendarDao,
    private val planningDao: PlanningDao,
    private val knowledgeDao: KnowledgeDao,
    private val financeDao: FinanceDao,
    private val syncDao: SyncDao
) {
    private val _lastDeletedItem = MutableStateFlow<TrashItemUi?>(null)
    val lastDeletedItem: StateFlow<TrashItemUi?> = _lastDeletedItem.asStateFlow()

    fun notifyDeleted(entityType: String, id: String, title: String, subtitle: String = "") {
        _lastDeletedItem.value = TrashItemUi(
            entityType = entityType.uppercase(),
            id = id,
            title = title,
            subtitle = subtitle,
            deletedAtUtc = System.currentTimeMillis()
        )
    }

    fun clearBanner() {
        _lastDeletedItem.value = null
    }

    suspend fun undoLastDelete() {
        val last = _lastDeletedItem.value ?: return
        restoreDeletedItem(last.entityType, last.id)
        _lastDeletedItem.value = null
    }

    fun observeAllDeletedItems(): Flow<List<TrashItemUi>> = combine(
        taskDao.observeDeleted(),
        habitDao.observeDeletedHabits(),
        calendarDao.observeDeletedEvents(),
        planningDao.observeDeletedProjects(),
        planningDao.observeDeletedGoals(),
        planningDao.observeDeletedRoutines(),
        knowledgeDao.observeDeletedNotes(),
        knowledgeDao.observeDeletedResources(),
        financeDao.observeDeletedTransactions()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[0] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val habits = arr[1] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val events = arr[2] as List<CalendarEventEntity>
        @Suppress("UNCHECKED_CAST")
        val projects = arr[3] as List<ProjectEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = arr[4] as List<GoalEntity>
        @Suppress("UNCHECKED_CAST")
        val routines = arr[5] as List<RoutineEntity>
        @Suppress("UNCHECKED_CAST")
        val notes = arr[6] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val resources = arr[7] as List<ResourceEntity>
        @Suppress("UNCHECKED_CAST")
        val txs = arr[8] as List<FinanceTransactionEntity>

        buildList {
            tasks.forEach { add(TrashItemUi("TASK", it.id, it.title, it.lifeArea, it.deletedAtUtc ?: 0L)) }
            habits.forEach { add(TrashItemUi("HABIT", it.id, it.title, it.category, it.deletedAtUtc ?: 0L)) }
            events.forEach { add(TrashItemUi("EVENT", it.id, it.title, it.timeDisplay, it.deletedAtUtc ?: 0L)) }
            projects.forEach { add(TrashItemUi("PROJECT", it.id, it.name, it.lifeArea, it.deletedAtUtc ?: 0L)) }
            goals.forEach { add(TrashItemUi("GOAL", it.id, it.title, "${it.currentValue}/${it.targetValue} ${it.unitLabel}", it.deletedAtUtc ?: 0L)) }
            routines.forEach { add(TrashItemUi("ROUTINE", it.id, it.title, it.scheduleHint, it.deletedAtUtc ?: 0L)) }
            notes.forEach { add(TrashItemUi("NOTE", it.id, it.title, it.lifeArea, it.deletedAtUtc ?: 0L)) }
            resources.forEach { add(TrashItemUi("RESOURCE", it.id, it.title, it.type, it.deletedAtUtc ?: 0L)) }
            txs.forEach { add(TrashItemUi("FINANCE", it.id, it.title, it.category, it.deletedAtUtc ?: 0L)) }
        }.sortedByDescending { it.deletedAtUtc }
    }

    suspend fun restoreDeletedItem(entityType: String, id: String) {
        val now = System.currentTimeMillis()
        when (entityType.uppercase()) {
            "TASK" -> taskDao.restore(id, now)
            "HABIT" -> habitDao.restoreHabit(id, now)
            "EVENT" -> calendarDao.restore(id)
            "PROJECT" -> planningDao.restoreProject(id, now)
            "GOAL" -> planningDao.restoreGoal(id, now)
            "ROUTINE" -> planningDao.restoreRoutine(id, now)
            "NOTE" -> knowledgeDao.restoreNote(id, now)
            "RESOURCE" -> knowledgeDao.restoreResource(id, now)
            "FINANCE" -> financeDao.restoreTransaction(id)
        }
        syncDao.enqueue(SyncOperationEntity(entityType = entityType.uppercase(), entityId = id, operation = "UPSERT"))
    }

    suspend fun purgeDeletedItem(entityType: String, id: String) {
        when (entityType.uppercase()) {
            "TASK" -> taskDao.purge(id)
            "HABIT" -> habitDao.purgeHabit(id)
            "EVENT" -> calendarDao.purge(id)
            "PROJECT" -> planningDao.purgeProject(id)
            "GOAL" -> planningDao.purgeGoal(id)
            "ROUTINE" -> planningDao.purgeRoutine(id)
            "NOTE" -> knowledgeDao.purgeNote(id)
            "RESOURCE" -> knowledgeDao.purgeResource(id)
            "FINANCE" -> financeDao.purgeTransaction(id)
        }
    }

    suspend fun emptyAllTrash() {
        val all = observeAllDeletedItems().first()
        all.forEach { purgeDeletedItem(it.entityType, it.id) }
    }
}
