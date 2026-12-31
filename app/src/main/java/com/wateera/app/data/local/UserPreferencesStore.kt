package com.wateera.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.wateeraDataStore by preferencesDataStore(name = "wateera_prefs_v3")

data class UserPrefs(
    val userName: String = "Youssef",
    val userEmail: String = "",
    val lastBroadcastId: String = "",
    val languageCode: String = "ar",
    val themeMode: String = "SYSTEM",
    val accentPreset: String = "VIOLET_PASTEL",
    val appLook: String = "TACTILE_EDITORIAL",
    val dualHijriCalendar: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val financeModuleEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val autoDriveBackup: Boolean = false
)

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val LAST_BROADCAST_ID = stringPreferencesKey("last_broadcast_id")
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent_preset")
        val APP_LOOK = stringPreferencesKey("app_look")
        val HIJRI = booleanPreferencesKey("dual_hijri")
        val BIOMETRIC = booleanPreferencesKey("biometric_lock")
        val FINANCE = booleanPreferencesKey("finance_enabled")
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val AUTO_UPDATE = booleanPreferencesKey("auto_check_updates")
        val AUTO_DRIVE_BACKUP = booleanPreferencesKey("auto_drive_backup")
    }

    val prefsFlow: Flow<UserPrefs> = context.wateeraDataStore.data.map { p ->
        UserPrefs(
            userName = p[Keys.USER_NAME] ?: "Youssef",
            userEmail = p[Keys.USER_EMAIL] ?: "",
            lastBroadcastId = p[Keys.LAST_BROADCAST_ID] ?: "",
            languageCode = p[Keys.LANGUAGE] ?: "ar",
            themeMode = p[Keys.THEME] ?: "SYSTEM",
            accentPreset = p[Keys.ACCENT] ?: "VIOLET_PASTEL",
            appLook = p[Keys.APP_LOOK] ?: "TACTILE_EDITORIAL",
            dualHijriCalendar = p[Keys.HIJRI] ?: true,
            biometricLockEnabled = p[Keys.BIOMETRIC] ?: false,
            financeModuleEnabled = p[Keys.FINANCE] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING] ?: false,
            autoCheckUpdates = p[Keys.AUTO_UPDATE] ?: true,
            autoDriveBackup = p[Keys.AUTO_DRIVE_BACKUP] ?: false
        )
    }

    suspend fun setUserName(name: String) { val c = name.trim(); if (c.isNotEmpty()) context.wateeraDataStore.edit { it[Keys.USER_NAME] = c } }
    suspend fun setUserEmail(email: String) {
        val clean = email.trim().lowercase()
        context.wateeraDataStore.edit { it[Keys.USER_EMAIL] = clean }
        context.getSharedPreferences("wateera_broadcast_state", Context.MODE_PRIVATE).edit().putString("current_user_email", clean).apply()
    }
    suspend fun setLastBroadcastId(id: String) { context.wateeraDataStore.edit { it[Keys.LAST_BROADCAST_ID] = id } }
    suspend fun toggleLanguage() { context.wateeraDataStore.edit { it[Keys.LANGUAGE] = if ((it[Keys.LANGUAGE] ?: "ar") == "ar") "en" else "ar" } }
    suspend fun cycleTheme() { context.wateeraDataStore.edit { it[Keys.THEME] = when (it[Keys.THEME] ?: "SYSTEM") { "SYSTEM" -> "LIGHT"; "LIGHT" -> "DARK"; else -> "SYSTEM" } } }
    suspend fun setAccentPreset(presetId: String) { context.wateeraDataStore.edit { it[Keys.ACCENT] = presetId } }
    suspend fun setAppLook(lookId: String) { context.wateeraDataStore.edit { it[Keys.APP_LOOK] = lookId } }
    suspend fun cycleAccent() { context.wateeraDataStore.edit { it[Keys.ACCENT] = when (it[Keys.ACCENT] ?: "EMERALD") { "EMERALD" -> "OCEAN"; "OCEAN" -> "LILAC"; else -> "EMERALD" } } }
    suspend fun setBiometricLock(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.BIOMETRIC] = enabled } }
    suspend fun setDualHijri(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.HIJRI] = enabled } }
    suspend fun setFinanceEnabled(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.FINANCE] = enabled } }
    suspend fun completeOnboarding() { context.wateeraDataStore.edit { it[Keys.ONBOARDING] = true } }
    suspend fun setAutoCheckUpdates(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.AUTO_UPDATE] = enabled } }
    suspend fun setAutoDriveBackup(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.AUTO_DRIVE_BACKUP] = enabled } }
}
