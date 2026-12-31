package com.wateera.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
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
    habitRepo: HabitRepository,
    knowledgeRepo: KnowledgeRepository,
    private val backupSyncRepo: BackupSyncRepository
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
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage() }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun setAccentPreset(presetId: String) = viewModelScope.launch { prefsStore.setAccentPreset(presetId) }
    fun setAppLook(lookId: String) = viewModelScope.launch { prefsStore.setAppLook(lookId) }
    fun setAutoDriveBackup(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoDriveBackup(enabled) }
    fun cycleAccent() = viewModelScope.launch { prefsStore.cycleAccent() }
    fun setDualHijri(enabled: Boolean) = viewModelScope.launch { prefsStore.setDualHijri(enabled) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricLock(enabled) }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
    fun restoreTask(id: String) = viewModelScope.launch { taskRepo.restore(id) }
    fun purgeTask(id: String) = viewModelScope.launch { taskRepo.purge(id) }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(backupSyncRepo.exportFullBackupJson())
    }

    fun restoreBackupJson(jsonText: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        onDone(backupSyncRepo.restoreFromBackupJson(jsonText))
    }

    fun triggerLocalSyncClear() = viewModelScope.launch { backupSyncRepo.markQueueSynced() }
}
