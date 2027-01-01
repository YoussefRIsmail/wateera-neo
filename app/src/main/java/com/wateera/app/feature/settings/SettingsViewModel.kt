package com.wateera.app.feature.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.HabitEntity
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.local.WateeraDatabase
import com.wateera.app.data.repository.TrashItemUi
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Immutable
data class SettingsStatsUi(
    val tasksCount: Int = 0,
    val habitsCount: Int = 0,
    val notesCount: Int = 0,
    val archivedTasks: List<TaskEntity> = emptyList(),
    val deletedTasks: List<TaskEntity> = emptyList(),
    val allDeletedItems: List<TrashItemUi> = emptyList(),
    val pendingSyncOps: Int = 0
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prefsStore: UserPreferencesStore,
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    knowledgeRepo: KnowledgeRepository,
    private val calendarRepo: CalendarRepository,
    private val backupSyncRepo: BackupSyncRepository,
    private val trashCoordinator: TrashUndoCoordinator,
    private val db: WateeraDatabase
) : ViewModel() {

    val stats: StateFlow<SettingsStatsUi> = combine(
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        knowledgeRepo.observeNotes(),
        taskRepo.observeArchived(),
        trashCoordinator.observeAllDeletedItems(),
        backupSyncRepo.observePendingSyncCount()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val allDeleted = arr[4] as List<TrashItemUi>
        SettingsStatsUi(
            tasksCount = (arr[0] as List<*>).size,
            habitsCount = (arr[1] as List<*>).size,
            notesCount = (arr[2] as List<*>).size,
            archivedTasks = arr[3] as List<TaskEntity>,
            deletedTasks = emptyList(),
            allDeletedItems = allDeleted,
            pendingSyncOps = arr[5] as Int
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStatsUi())

    fun setUserName(name: String) = viewModelScope.launch { prefsStore.setUserName(name) }
    fun setUserEmail(email: String) = viewModelScope.launch { prefsStore.setUserEmail(email) }
    fun setProfilePhotoPath(path: String) = viewModelScope.launch { prefsStore.setProfilePhotoPath(path) }
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage(); WateeraWidgetProvider.requestUpdate(appContext) }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun setAccentPreset(presetId: String) = viewModelScope.launch { prefsStore.setAccentPreset(presetId) }
    fun setAppLook(lookId: String) = viewModelScope.launch { prefsStore.setAppLook(lookId) }
    fun setAutoDriveBackup(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoDriveBackup(enabled) }
    fun setCalendarSyncIntervalHours(hours: Int) = viewModelScope.launch { prefsStore.setCalendarSyncIntervalHours(hours) }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
    fun setComplementaryProfile(religion: String, gender: String) = viewModelScope.launch {
        prefsStore.setComplementaryProfile(religion, gender)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun restoreTask(id: String) = viewModelScope.launch {
        taskRepo.restore(id)
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun purgeTask(id: String) = viewModelScope.launch { taskRepo.purge(id) }

    fun restoreDeletedItem(entityType: String, id: String) = viewModelScope.launch {
        trashCoordinator.restoreDeletedItem(entityType, id)
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun purgeDeletedItem(entityType: String, id: String) = viewModelScope.launch {
        trashCoordinator.purgeDeletedItem(entityType, id)
    }
    fun emptyAllTrash() = viewModelScope.launch {
        trashCoordinator.emptyAllTrash()
        WateeraWidgetProvider.requestUpdate(appContext)
    }

    fun getLocalEventsForSync(onReady: (List<CalendarEventEntity>) -> Unit) = viewModelScope.launch {
        onReady(calendarRepo.observeEvents().first().filter { !it.id.startsWith("gcal_") && !it.moduleLabel.startsWith("Google", ignoreCase = true) })
    }

    suspend fun markLocalEventSynced(localEvent: CalendarEventEntity, googleRawId: String) {
        calendarRepo.markLocalEventSyncedToGoogle(localEvent, googleRawId)
    }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(backupSyncRepo.exportFullBackupJson())
    }

    fun restoreBackupJson(jsonText: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = backupSyncRepo.restoreFromBackupJson(jsonText)
        if (ok) {
            WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
            WateeraWidgetProvider.requestUpdate(appContext)
        }
        onDone(ok)
    }

    fun importGoogleCalendarEvents(events: List<GoogleAccountSyncManager.ImportedGoogleEvent>, onDone: (Int) -> Unit) = viewModelScope.launch {
        val entities = events.map { ev ->
            CalendarEventEntity(
                id = ev.id,
                title = ev.title,
                moduleLabel = "Google Calendar",
                location = ev.location,
                epochDay = ev.epochDay,
                startHour = ev.startHour,
                durationMinutes = ev.durationMinutes,
                timeDisplay = ev.timeDisplay,
                toneIndex = 1
            )
        }
        calendarRepo.savePulledEvents(entities)
        onDone(entities.size)
    }

    fun setStreakFreeze(active: Boolean) = viewModelScope.launch { prefsStore.setStreakFreeze(active) }

    fun resetUserDataPreservingTemplates(onDone: () -> Unit) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
        prefsStore.markStarterSeeded()
        WateeraWidgetProvider.requestUpdate(appContext)
        onDone()
    }

    fun triggerLocalSyncClear() = viewModelScope.launch { backupSyncRepo.markQueueSynced() }

    fun setThemeMode(mode: String) = viewModelScope.launch { prefsStore.setThemeMode(mode) }
    fun setLanguageCode(code: String) = viewModelScope.launch { prefsStore.setLanguageCode(code); WateeraWidgetProvider.requestUpdate(appContext) }
    fun setFontScaleStep(step: Int) = viewModelScope.launch { prefsStore.setFontScaleStep(step) }

    fun addStarterPackItems(items: List<Pair<String, String>>, onDone: (Int) -> Unit) = viewModelScope.launch {
        val existingTitles = habitRepo.observeHabits().first().map { it.title.trim().lowercase() }.toSet()
        var added = 0
        items.forEachIndexed { idx, (title, category) ->
            if (title.trim().lowercase() !in existingTitles) {
                habitRepo.saveHabit(
                    HabitEntity(
                        title = title,
                        category = category,
                        weeklyTargetDays = 7,
                        targetDays = 30,
                        toneIndex = idx % 3
                    )
                )
                added++
            }
        }
        WateeraWidgetProvider.requestUpdate(appContext)
        onDone(added)
    }
}
