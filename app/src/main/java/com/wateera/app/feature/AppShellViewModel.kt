package com.wateera.app.feature

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.BuildConfig
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.core.update.AppUpdateChecker
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.data.repository.TrashItemUi
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppShellViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prefsStore: UserPreferencesStore,
    private val taskRepository: TaskRepository,
    private val trashUndoCoordinator: TrashUndoCoordinator
) : ViewModel() {
    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val prefs: StateFlow<UserPrefs> = prefsStore.prefsFlow
        .onEach { _prefsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPrefs())

    val lastDeletedItem: StateFlow<TrashItemUi?> = trashUndoCoordinator.lastDeletedItem

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _manualCheckActive = MutableStateFlow(false)
    val manualCheckActive: StateFlow<Boolean> = _manualCheckActive.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    val pendingTodayCount: StateFlow<Int> = taskRepository.observeActive()
        .map { list ->
            val today = java.time.LocalDate.now().toEpochDay()
            list.count { !it.isCompleted && (it.dueEpochDay == null || it.dueEpochDay <= today) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        viewModelScope.launch {
            val currentPrefs = prefsStore.prefsFlow.first()
            _prefsLoaded.value = true
            if (!currentPrefs.starterSeeded) {
                taskRepository.seedStarterIfEmpty(isArabic = currentPrefs.languageCode == "ar")
                prefsStore.markStarterSeeded()
            }
            WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, currentPrefs)
            if (currentPrefs.autoCheckUpdates) checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value is UpdateCheckState.Checking) return
        viewModelScope.launch {
            _manualCheckActive.value = manual
            _updateState.value = UpdateCheckState.Checking
            val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            _updateState.value = if (!manual && result is UpdateCheckState.Error) UpdateCheckState.Idle else result
        }
    }

    fun downloadAndInstallUpdate(context: android.content.Context, downloadUrl: String, fallbackUrl: String) {
        viewModelScope.launch {
            _downloadProgress.value = 0f
            val res = AppUpdateChecker.downloadApk(context, downloadUrl) { _downloadProgress.value = it }
            _downloadProgress.value = null
            res.onSuccess { file ->
                runCatching { context.startActivity(AppUpdateChecker.installApkIntent(context, file)) }
                    .onFailure { runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) } }
            }.onFailure {
                runCatching { context.startActivity(AppUpdateChecker.openBrowserIntent(fallbackUrl)) }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateCheckState.Idle
        _manualCheckActive.value = false
        _downloadProgress.value = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoCheckUpdates(enabled) }
    fun notifyTaskDeleted(id: String) { trashUndoCoordinator.notifyDeleted("TASK", id, "") }
    fun undoLastDelete() = viewModelScope.launch {
        trashUndoCoordinator.undoLastDelete()
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun clearDeleteBanner() { trashUndoCoordinator.clearBanner() }
    fun toggleLanguage() = viewModelScope.launch { prefsStore.toggleLanguage(); WateeraWidgetProvider.requestUpdate(appContext) }
    fun cycleTheme() = viewModelScope.launch { prefsStore.cycleTheme() }
    fun setAccentPreset(id: String) = viewModelScope.launch { prefsStore.setAccentPreset(id) }
    fun saveGoogleProfile(name: String, email: String) = viewModelScope.launch {
        prefsStore.setUserName(name)
        prefsStore.setUserEmail(email)
    }
    fun setFinanceEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setFinanceEnabled(enabled) }
    fun completeOnboarding() = viewModelScope.launch { prefsStore.completeOnboarding() }
    fun setComplementaryProfile(religion: String, gender: String) = viewModelScope.launch {
        prefsStore.setComplementaryProfile(religion, gender)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun dismissComplementaryPrompt() = viewModelScope.launch { prefsStore.dismissComplementaryPrompt() }
    fun setPrayerCity(cityId: String) = viewModelScope.launch {
        prefsStore.setPrayerCity(cityId)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun setPrayerAuthority(authorityId: String) = viewModelScope.launch {
        prefsStore.setPrayerAuthority(authorityId)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun setHanafiAsr(hanafi: Boolean) = viewModelScope.launch {
        prefsStore.setHanafiAsr(hanafi)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun setExcuseMode(active: Boolean) = viewModelScope.launch {
        prefsStore.setExcuseMode(active)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun togglePrayerDone(prayerKey: String) = viewModelScope.launch {
        prefsStore.togglePrayerDone(prayerKey)
        WateeraWidgetProvider.requestUpdate(appContext)
    }
    fun togglePrayerNotification(prayerKey: String, onToggled: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val enabled = prefsStore.togglePrayerNotification(prayerKey)
        WateeraAlarmScheduler.reschedulePrayerNotifications(appContext, prefsStore.prefsFlow.first())
        onToggled(enabled)
    }
    fun setAdhkarCount(index: Int, count: Int) = viewModelScope.launch { prefsStore.setAdhkarCount(index, count) }
    fun resetAdhkarCount(index: Int) = viewModelScope.launch { prefsStore.resetAdhkarCount(index) }
    fun setStreakFreeze(active: Boolean) = viewModelScope.launch { prefsStore.setStreakFreeze(active) }
    fun markMorningRitualDone() = viewModelScope.launch { prefsStore.markMorningRitualDone() }
    fun markEveningRitualDone() = viewModelScope.launch { prefsStore.markEveningRitualDone() }

    fun setNavBarOrderCsv(csv: String) = viewModelScope.launch { prefsStore.setNavBarOrderCsv(csv) }
}
