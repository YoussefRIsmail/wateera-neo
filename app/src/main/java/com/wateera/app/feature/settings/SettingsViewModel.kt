package com.wateera.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.HabitEntity
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.local.WateeraDatabase
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SettingsStatsUi(
    val tasksCount: Int = 0,
    val habitsCount: Int = 0,
    val notesCount: Int = 0,
    val archivedTasks: List<TaskEntity> = emptyList(),
    val deletedTasks: List<TaskEntity> = emptyList(),
    val pendingSyncOps: Int = 0
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefsStore: UserPreferencesStore,
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    knowledgeRepo: KnowledgeRepository,
    private val calendarRepo: CalendarRepository,
    private val backupSyncRepo: BackupSyncRepository,
    private val db: WateeraDatabase
) : ViewModel() {

    val stats: StateFlow<SettingsStatsUi> = combine(
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        knowledgeRepo.observeNotes(),
        taskRepo.observeArchived(),
        taskRepo.observeDeleted(),
        backupSyncRepo.observePendingSyncCount()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        SettingsStatsUi(
            tasksCount = (arr[0] as List<*>).size,
            habitsCount = (arr[1] as List<*>).size,
            notesCount = (arr[2] as List<*>).size,
            archivedTasks = arr[3] as List<TaskEntity>,
            deletedTasks = arr[4] as List<TaskEntity>,
            pendingSyncOps = arr[5] as Int
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStatsUi())

    fun setUserName(name: String) = viewModelScope.launch { prefsStore.setUserName(name) }
    fun setUserEmail(email: String) = viewModelScope.launch { prefsStore.setUserEmail(email) }
    fun setProfilePhotoPath(path: String) = viewModelScope.launch { prefsStore.setProfilePhotoPath(path) }
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage() }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun setAccentPreset(presetId: String) = viewModelScope.launch { prefsStore.setAccentPreset(presetId) }
    fun setAppLook(lookId: String) = viewModelScope.launch { prefsStore.setAppLook(lookId) }
    fun setAutoDriveBackup(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoDriveBackup(enabled) }
    fun setCalendarSyncIntervalHours(hours: Int) = viewModelScope.launch { prefsStore.setCalendarSyncIntervalHours(hours) }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
    fun setComplementaryProfile(religion: String, gender: String) = viewModelScope.launch { prefsStore.setComplementaryProfile(religion, gender) }
    fun restoreTask(id: String) = viewModelScope.launch { taskRepo.restore(id) }
    fun purgeTask(id: String) = viewModelScope.launch { taskRepo.purge(id) }

    fun getLocalEventsForSync(onReady: (List<CalendarEventEntity>) -> Unit) = viewModelScope.launch {
        onReady(calendarRepo.observeEvents().first().filter { !it.id.startsWith("gcal_") && !it.moduleLabel.startsWith("Google", ignoreCase = true) })
    }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(backupSyncRepo.exportFullBackupJson())
    }

    fun restoreBackupJson(jsonText: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        onDone(backupSyncRepo.restoreFromBackupJson(jsonText))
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

    /**
     * Resets ALL user data to zero while preserving built-in quick-add templates and app UI preferences.
     */
    fun setStreakFreeze(active: Boolean) = viewModelScope.launch { prefsStore.setStreakFreeze(active) }

    fun resetUserDataPreservingTemplates(onDone: () -> Unit) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
        prefsStore.markStarterSeeded()
        onDone()
    }

    fun triggerLocalSyncClear() = viewModelScope.launch { backupSyncRepo.markQueueSynced() }

    fun setThemeMode(mode: String) = viewModelScope.launch { prefsStore.setThemeMode(mode) }
    fun setLanguageCode(code: String) = viewModelScope.launch { prefsStore.setLanguageCode(code) }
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
        onDone(added)
    }
}
