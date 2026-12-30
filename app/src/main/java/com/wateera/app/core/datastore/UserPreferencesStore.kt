package com.wateera.app.core.datastore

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

private val Context.wateeraDataStore by preferencesDataStore(name = "wateera_prefs")

data class UserPrefs(
    val userName: String = "Youssef",
    val languageCode: String = "ar",
    val themeMode: String = "SYSTEM",
    val accentPreset: String = "EMERALD",
    val dualHijriCalendar: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val financeModuleEnabled: Boolean = false,
    val cloudSyncActive: Boolean = false,
    val autoCheckUpdates: Boolean = true
)

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent_preset")
        val HIJRI = booleanPreferencesKey("dual_hijri")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val BIOMETRIC = booleanPreferencesKey("biometric_lock")
        val FINANCE = booleanPreferencesKey("finance_enabled")
        val CLOUD_SYNC = booleanPreferencesKey("cloud_sync_active")
        val AUTO_UPDATE = booleanPreferencesKey("auto_check_updates")
    }

    val prefsFlow: Flow<UserPrefs> = context.wateeraDataStore.data.map { p ->
        UserPrefs(
            userName = p[Keys.USER_NAME] ?: "Youssef",
            languageCode = p[Keys.LANGUAGE] ?: "ar",
            themeMode = p[Keys.THEME] ?: "SYSTEM",
            accentPreset = p[Keys.ACCENT] ?: "EMERALD",
            dualHijriCalendar = p[Keys.HIJRI] ?: true,
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            biometricLockEnabled = p[Keys.BIOMETRIC] ?: false,
            financeModuleEnabled = p[Keys.FINANCE] ?: false,
            cloudSyncActive = p[Keys.CLOUD_SYNC] ?: false,
            autoCheckUpdates = p[Keys.AUTO_UPDATE] ?: true
        )
    }

    suspend fun setUserName(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            context.wateeraDataStore.edit { it[Keys.USER_NAME] = clean }
        }
    }

    suspend fun toggleLanguage() {
        context.wateeraDataStore.edit { p ->
            val current = p[Keys.LANGUAGE] ?: "ar"
            p[Keys.LANGUAGE] = if (current == "ar") "en" else "ar"
        }
    }

    suspend fun cycleTheme() {
        context.wateeraDataStore.edit { p ->
            val current = p[Keys.THEME] ?: "SYSTEM"
            p[Keys.THEME] = when (current) {
                "SYSTEM" -> "LIGHT"
                "LIGHT" -> "DARK"
                else -> "SYSTEM"
            }
        }
    }

    suspend fun cycleAccent() {
        context.wateeraDataStore.edit { p ->
            val current = p[Keys.ACCENT] ?: "EMERALD"
            p[Keys.ACCENT] = when (current) {
                "EMERALD" -> "OCEAN"
                "OCEAN" -> "LILAC"
                else -> "EMERALD"
            }
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.wateeraDataStore.edit { it[Keys.BIOMETRIC] = enabled }
    }

    suspend fun setDualHijri(enabled: Boolean) {
        context.wateeraDataStore.edit { it[Keys.HIJRI] = enabled }
    }

    suspend fun setFinanceEnabled(enabled: Boolean) {
        context.wateeraDataStore.edit { it[Keys.FINANCE] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.wateeraDataStore.edit { it[Keys.AUTO_UPDATE] = enabled }
    }
}
