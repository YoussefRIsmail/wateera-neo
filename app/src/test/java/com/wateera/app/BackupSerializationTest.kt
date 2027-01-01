package com.wateera.app

import com.wateera.app.data.local.HabitLogEntity
import com.wateera.app.data.local.SubtaskEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.repository.CalendarRepositoryImpl
import com.wateera.app.data.repository.WateeraBackupV3
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun backupV3_roundTripPreservesSubtasksHabitLogsAndPreferences() {
        val backup = WateeraBackupV3(
            subtasks = listOf(
                SubtaskEntity(id = "sub-1", parentTaskId = "task-1", title = "Draft outline", isCompleted = true)
            ),
            habitLogs = listOf(
                HabitLogEntity(id = "log-1", habitId = "hab-1", epochDay = 20819L, note = "Done")
            ),
            preferences = mapOf("languageCode" to "ar", "prayerCityId" to "MAKKAH", "prayerNotifyCsv" to "FAJR,MAGHRIB")
        )

        val encoded = json.encodeToString(backup)
        assertTrue(encoded.contains("\"subtasks\""))
        assertTrue(encoded.contains("\"habitLogs\""))
        assertTrue(encoded.contains("\"parentTaskId\""))
        assertTrue(encoded.contains("\"preferences\""))

        val decoded = json.decodeFromString<WateeraBackupV3>(encoded)
        assertEquals(1, decoded.subtasks.size)
        assertEquals("Draft outline", decoded.subtasks.first().title)
        assertEquals(true, decoded.subtasks.first().isCompleted)
        assertEquals(1, decoded.habitLogs.size)
        assertEquals("hab-1", decoded.habitLogs.first().habitId)
        assertEquals(20819L, decoded.habitLogs.first().epochDay)
        assertEquals("MAKKAH", decoded.preferences["prayerCityId"])
        assertEquals("FAJR,MAGHRIB", decoded.preferences["prayerNotifyCsv"])
    }

    @Test
    fun googleEventIdExtraction_handlesUnderscoresInRawIds() {
        assertEquals("abc_def_123", CalendarRepositoryImpl.extractGoogleRawId("gcal_primary_abc_def_123"))
        assertEquals("xyz_987", CalendarRepositoryImpl.extractGoogleRawId("gcal_-12345_xyz_987"))
        assertEquals("", CalendarRepositoryImpl.extractGoogleRawId("local-uuid-123"))
    }

    @Test
    fun adhkarCountsParser_roundTripsValidEntriesAndIgnoresNoise() {
        val parsed = UserPreferencesStore.parseAdhkarCounts("0:2, 2:15, bad, 3:0, 4:33")
        assertEquals(mapOf(0 to 2, 2 to 15, 4 to 33), parsed)
    }
}
