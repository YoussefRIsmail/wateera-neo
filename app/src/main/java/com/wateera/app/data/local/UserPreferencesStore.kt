package com.wateera.app.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.wateeraDataStore by preferencesDataStore(name = "wateera_prefs")

@Immutable
data class UserPrefs(
    val userName: String = "",
    val userEmail: String = "",
    val profilePhotoPath: String = "",
    val lastBroadcastId: String = "",
    val languageCode: String = "ar",
    val themeMode: String = "SYSTEM",
    val accentPreset: String = "WATEERA_SAKINA",
    val appLook: String = "CALM_DOT_GRID",
    val fontScaleStep: Int = 1,
    val navBarOrderCsv: String = "today,calendar,notebook,insights",
    val dualHijriCalendar: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val financeModuleEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val autoDriveBackup: Boolean = false,
    val starterSeeded: Boolean = false,
    // Streak Freeze / Vacation Pause Mode
    val streakFreezeActive: Boolean = false,
    val streakFreezeStartEpochDay: Long = 0L,
    // 2-Minute Daily Ritual tracking
    val lastMorningRitualDate: String = "",
    val lastEveningRitualDate: String = "",
    // Optional complementary fields (asked at most ONCE, never forced)
    val religion: String = "", // "", "MUSLIM", "OTHER", "SKIPPED"
    val gender: String = "",   // "", "MALE", "FEMALE", "SKIPPED"
    val complementaryPromptShown: Boolean = false,
    val prayerCityId: String = "CAIRO",
    val excuseActive: Boolean = false,
    val excuseStartEpochDay: Long = 0L,
    val completedPrayersDate: String = "",
    val completedPrayersCsv: String = "",
    val prayerNotifyCsv: String = "", // Opt-in per-prayer alerts (OFF by default)
    val adhkarCountsDate: String = "",
    val adhkarCountsCsv: String = "", // format: "0:2,1:3,2:15"
    val calendarSyncIntervalHours: Int = 24, // 1, 7, 24, 168 (weekly), or 0 (manual)
    val prayerAuthorityId: String = "EGYPT",
    val hanafiAsr: Boolean = false
)

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo_path")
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
        val STARTER_SEEDED = booleanPreferencesKey("starter_seeded")
        val STREAK_FREEZE_ACTIVE = booleanPreferencesKey("streak_freeze_active")
        val STREAK_FREEZE_START = longPreferencesKey("streak_freeze_start")
        val MORNING_RITUAL_DATE = stringPreferencesKey("morning_ritual_date")
        val EVENING_RITUAL_DATE = stringPreferencesKey("evening_ritual_date")
        val RELIGION = stringPreferencesKey("optional_religion")
        val GENDER = stringPreferencesKey("optional_gender")
        val COMP_PROMPT_SHOWN = booleanPreferencesKey("complementary_prompt_shown")
        val PRAYER_CITY = stringPreferencesKey("prayer_city_id")
        val EXCUSE_ACTIVE = booleanPreferencesKey("prayer_excuse_active")
        val EXCUSE_START = longPreferencesKey("prayer_excuse_start")
        val PRAYERS_DATE = stringPreferencesKey("prayers_completed_date")
        val PRAYERS_CSV = stringPreferencesKey("prayers_completed_csv")
        val PRAYER_NOTIFY_CSV = stringPreferencesKey("prayer_notify_csv")
        val ADHKAR_DATE = stringPreferencesKey("adhkar_counts_date")
        val ADHKAR_CSV = stringPreferencesKey("adhkar_counts_csv")
        val CAL_SYNC_HOURS = intPreferencesKey("calendar_sync_interval_hours")
        val PRAYER_AUTHORITY = stringPreferencesKey("prayer_authority_id")
        val HANAFI_ASR = booleanPreferencesKey("prayer_hanafi_asr")
        val FONT_SCALE_STEP = intPreferencesKey("font_scale_step")
        val NAV_BAR_ORDER = stringPreferencesKey("nav_bar_order_csv")
    }

    val prefsFlow: Flow<UserPrefs> = context.wateeraDataStore.data.map { p ->
        UserPrefs(
            userName = p[Keys.USER_NAME] ?: "",
            userEmail = p[Keys.USER_EMAIL] ?: "",
            profilePhotoPath = p[Keys.PROFILE_PHOTO] ?: "",
            lastBroadcastId = p[Keys.LAST_BROADCAST_ID] ?: "",
            languageCode = p[Keys.LANGUAGE] ?: "ar",
            themeMode = p[Keys.THEME] ?: "SYSTEM",
            accentPreset = p[Keys.ACCENT] ?: "WATEERA_SAKINA",
            appLook = p[Keys.APP_LOOK] ?: "CALM_DOT_GRID",
            fontScaleStep = p[Keys.FONT_SCALE_STEP] ?: 1,
            navBarOrderCsv = p[Keys.NAV_BAR_ORDER] ?: "today,calendar,notebook,insights",
            dualHijriCalendar = p[Keys.HIJRI] ?: true,
            biometricLockEnabled = p[Keys.BIOMETRIC] ?: false,
            financeModuleEnabled = p[Keys.FINANCE] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING] ?: false,
            autoCheckUpdates = p[Keys.AUTO_UPDATE] ?: true,
            autoDriveBackup = p[Keys.AUTO_DRIVE_BACKUP] ?: false,
            starterSeeded = p[Keys.STARTER_SEEDED] ?: false,
            streakFreezeActive = p[Keys.STREAK_FREEZE_ACTIVE] ?: false,
            streakFreezeStartEpochDay = p[Keys.STREAK_FREEZE_START] ?: 0L,
            lastMorningRitualDate = p[Keys.MORNING_RITUAL_DATE] ?: "",
            lastEveningRitualDate = p[Keys.EVENING_RITUAL_DATE] ?: "",
            religion = p[Keys.RELIGION] ?: "",
            gender = p[Keys.GENDER] ?: "",
            complementaryPromptShown = p[Keys.COMP_PROMPT_SHOWN] ?: false,
            prayerCityId = p[Keys.PRAYER_CITY] ?: "CAIRO",
            excuseActive = p[Keys.EXCUSE_ACTIVE] ?: false,
            excuseStartEpochDay = p[Keys.EXCUSE_START] ?: 0L,
            completedPrayersDate = p[Keys.PRAYERS_DATE] ?: "",
            completedPrayersCsv = p[Keys.PRAYERS_CSV] ?: "",
            prayerNotifyCsv = p[Keys.PRAYER_NOTIFY_CSV] ?: "",
            adhkarCountsDate = p[Keys.ADHKAR_DATE] ?: "",
            adhkarCountsCsv = p[Keys.ADHKAR_CSV] ?: "",
            calendarSyncIntervalHours = p[Keys.CAL_SYNC_HOURS] ?: 24,
            prayerAuthorityId = p[Keys.PRAYER_AUTHORITY] ?: "EGYPT",
            hanafiAsr = p[Keys.HANAFI_ASR] ?: false
        )
    }

    suspend fun setUserName(name: String) { context.wateeraDataStore.edit { it[Keys.USER_NAME] = name.trim() } }
    suspend fun setUserEmail(email: String) { context.wateeraDataStore.edit { it[Keys.USER_EMAIL] = email.trim().lowercase() } }
    suspend fun setProfilePhotoPath(path: String) { context.wateeraDataStore.edit { it[Keys.PROFILE_PHOTO] = path.trim() } }
    suspend fun setLastBroadcastId(id: String) { context.wateeraDataStore.edit { it[Keys.LAST_BROADCAST_ID] = id } }
    suspend fun toggleLanguage() { context.wateeraDataStore.edit { it[Keys.LANGUAGE] = if ((it[Keys.LANGUAGE] ?: "ar") == "ar") "en" else "ar" } }
    suspend fun cycleTheme() { context.wateeraDataStore.edit { it[Keys.THEME] = when (it[Keys.THEME] ?: "SYSTEM") { "SYSTEM" -> "LIGHT"; "LIGHT" -> "DARK"; else -> "SYSTEM" } } }
    suspend fun setAccentPreset(presetId: String) { context.wateeraDataStore.edit { it[Keys.ACCENT] = presetId } }
    suspend fun setAppLook(lookId: String) { context.wateeraDataStore.edit { it[Keys.APP_LOOK] = lookId } }
    suspend fun cycleAccent() { context.wateeraDataStore.edit { it[Keys.ACCENT] = when (it[Keys.ACCENT] ?: "VIOLET_PASTEL") { "VIOLET_PASTEL" -> "EMERALD"; "EMERALD" -> "THINGS"; else -> "VIOLET_PASTEL" } } }
    suspend fun setBiometricLock(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.BIOMETRIC] = enabled } }
    suspend fun setDualHijri(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.HIJRI] = enabled } }
    suspend fun setFinanceEnabled(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.FINANCE] = enabled } }
    suspend fun completeOnboarding() { context.wateeraDataStore.edit { it[Keys.ONBOARDING] = true } }
    suspend fun setAutoCheckUpdates(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.AUTO_UPDATE] = enabled } }
    suspend fun setAutoDriveBackup(enabled: Boolean) { context.wateeraDataStore.edit { it[Keys.AUTO_DRIVE_BACKUP] = enabled } }
    suspend fun markStarterSeeded() { context.wateeraDataStore.edit { it[Keys.STARTER_SEEDED] = true } }
    suspend fun setStreakFreeze(active: Boolean) {
        context.wateeraDataStore.edit {
            it[Keys.STREAK_FREEZE_ACTIVE] = active
            if (active) it[Keys.STREAK_FREEZE_START] = LocalDate.now().toEpochDay()
            else it[Keys.STREAK_FREEZE_START] = 0L
        }
    }
    suspend fun markMorningRitualDone() {
        context.wateeraDataStore.edit { it[Keys.MORNING_RITUAL_DATE] = LocalDate.now().toString() }
    }
    suspend fun markEveningRitualDone() {
        context.wateeraDataStore.edit { it[Keys.EVENING_RITUAL_DATE] = LocalDate.now().toString() }
    }
    suspend fun setCalendarSyncIntervalHours(hours: Int) { context.wateeraDataStore.edit { it[Keys.CAL_SYNC_HOURS] = hours } }
    suspend fun setPrayerAuthority(authorityId: String) { context.wateeraDataStore.edit { it[Keys.PRAYER_AUTHORITY] = authorityId } }
    suspend fun setHanafiAsr(hanafi: Boolean) { context.wateeraDataStore.edit { it[Keys.HANAFI_ASR] = hanafi } }

    suspend fun setComplementaryProfile(religion: String, gender: String) {
        context.wateeraDataStore.edit {
            it[Keys.RELIGION] = religion
            it[Keys.GENDER] = gender
            it[Keys.COMP_PROMPT_SHOWN] = true
            if (religion != "MUSLIM" || gender != "FEMALE") {
                it[Keys.EXCUSE_ACTIVE] = false
            }
        }
    }

    suspend fun dismissComplementaryPrompt() {
        context.wateeraDataStore.edit { it[Keys.COMP_PROMPT_SHOWN] = true }
    }

    suspend fun setPrayerCity(cityId: String) {
        context.wateeraDataStore.edit { it[Keys.PRAYER_CITY] = cityId }
    }

    suspend fun setExcuseMode(active: Boolean) {
        context.wateeraDataStore.edit {
            it[Keys.EXCUSE_ACTIVE] = active
            if (active) it[Keys.EXCUSE_START] = LocalDate.now().toEpochDay()
        }
    }

    suspend fun togglePrayerDone(prayerKey: String) {
        val today = LocalDate.now().toString()
        context.wateeraDataStore.edit { prefs ->
            val currentCsv = if (prefs[Keys.PRAYERS_DATE] == today) prefs[Keys.PRAYERS_CSV].orEmpty() else ""
            val set = currentCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (!set.add(prayerKey)) set.remove(prayerKey)
            prefs[Keys.PRAYERS_DATE] = today
            prefs[Keys.PRAYERS_CSV] = set.joinToString(",")
        }
    }

    suspend fun togglePrayerNotification(prayerKey: String): Boolean {
        var nowEnabled = false
        context.wateeraDataStore.edit { prefs ->
            val set = prefs[Keys.PRAYER_NOTIFY_CSV].orEmpty()
                .split(",")
                .map { it.trim().uppercase() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            val normalized = prayerKey.trim().uppercase()
            if (set.contains(normalized)) {
                set.remove(normalized)
                nowEnabled = false
            } else {
                set.add(normalized)
                nowEnabled = true
            }
            prefs[Keys.PRAYER_NOTIFY_CSV] = set.joinToString(",")
        }
        return nowEnabled
    }

    suspend fun setAdhkarCount(index: Int, count: Int) {
        val today = LocalDate.now().toString()
        context.wateeraDataStore.edit { prefs ->
            val existing = if (prefs[Keys.ADHKAR_DATE] == today) prefs[Keys.ADHKAR_CSV].orEmpty() else ""
            val map = parseAdhkarCounts(existing).toMutableMap()
            if (count <= 0) map.remove(index) else map[index] = count
            prefs[Keys.ADHKAR_DATE] = today
            prefs[Keys.ADHKAR_CSV] = map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        }
    }

    suspend fun resetAdhkarCount(index: Int) = setAdhkarCount(index, 0)

    suspend fun exportBackupPrefsMap(): Map<String, String> {
        val p = prefsFlow.first()
        return mapOf(
            "languageCode" to p.languageCode,
            "themeMode" to p.themeMode,
            "accentPreset" to p.accentPreset,
            "appLook" to p.appLook,
            "fontScaleStep" to p.fontScaleStep.toString(),
            "navBarOrderCsv" to p.navBarOrderCsv,
            "dualHijriCalendar" to p.dualHijriCalendar.toString(),
            "financeModuleEnabled" to p.financeModuleEnabled.toString(),
            "religion" to p.religion,
            "gender" to p.gender,
            "prayerCityId" to p.prayerCityId,
            "prayerAuthorityId" to p.prayerAuthorityId,
            "hanafiAsr" to p.hanafiAsr.toString(),
            "prayerNotifyCsv" to p.prayerNotifyCsv,
            "calendarSyncIntervalHours" to p.calendarSyncIntervalHours.toString()
        )
    }

    suspend fun restoreBackupPrefsMap(map: Map<String, String>) {
        if (map.isEmpty()) return
        context.wateeraDataStore.edit { prefs ->
            map["languageCode"]?.takeIf { it == "ar" || it == "en" }?.let { prefs[Keys.LANGUAGE] = it }
            map["themeMode"]?.takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") }?.let { prefs[Keys.THEME] = it }
            map["accentPreset"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.ACCENT] = it }
            map["appLook"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.APP_LOOK] = it }
            map["fontScaleStep"]?.toIntOrNull()?.let { prefs[Keys.FONT_SCALE_STEP] = it.coerceIn(0, 3) }
            map["navBarOrderCsv"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.NAV_BAR_ORDER] = it }
            map["dualHijriCalendar"]?.toBooleanStrictOrNull()?.let { prefs[Keys.HIJRI] = it }
            map["financeModuleEnabled"]?.toBooleanStrictOrNull()?.let { prefs[Keys.FINANCE] = it }
            map["religion"]?.let { prefs[Keys.RELIGION] = it }
            map["gender"]?.let { prefs[Keys.GENDER] = it }
            map["prayerCityId"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.PRAYER_CITY] = it }
            map["prayerAuthorityId"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.PRAYER_AUTHORITY] = it }
            map["hanafiAsr"]?.toBooleanStrictOrNull()?.let { prefs[Keys.HANAFI_ASR] = it }
            map["prayerNotifyCsv"]?.let { prefs[Keys.PRAYER_NOTIFY_CSV] = it }
            map["calendarSyncIntervalHours"]?.toIntOrNull()?.let { prefs[Keys.CAL_SYNC_HOURS] = it }
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.wateeraDataStore.edit { it[Keys.THEME] = mode }
    }

    suspend fun setLanguageCode(code: String) {
        context.wateeraDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setFontScaleStep(step: Int) {
        context.wateeraDataStore.edit { it[Keys.FONT_SCALE_STEP] = step.coerceIn(0, 3) }
    }

    suspend fun setNavBarOrderCsv(csv: String) {
        context.wateeraDataStore.edit { it[Keys.NAV_BAR_ORDER] = csv }
    }

    companion object {
        fun parseAdhkarCounts(csv: String): Map<Int, Int> = csv
            .split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val k = parts[0].trim().toIntOrNull()
                    val v = parts[1].trim().toIntOrNull()
                    if (k != null && v != null && v > 0) k to v else null
                } else null
            }
            .toMap()
    }
}
