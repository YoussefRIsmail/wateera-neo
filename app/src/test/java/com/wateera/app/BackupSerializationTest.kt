package com.wateera.app

import com.wateera.app.data.local.HabitLogEntity
import com.wateera.app.data.local.SubtaskEntity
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
    fun backupV3_roundTripPreservesSubtasksAndHabitLogs() {
        val backup = WateeraBackupV3(
            subtasks = listOf(
                SubtaskEntity(id = "sub-1", parentTaskId = "task-1", title = "Draft outline", isCompleted = true)
            ),
            habitLogs = listOf(
                HabitLogEntity(id = "log-1", habitId = "hab-1", epochDay = 20819L, note = "Done")
            )
        )

        val encoded = json.encodeToString(backup)
        assertTrue(encoded.contains("\"subtasks\""))
        assertTrue(encoded.contains("\"habitLogs\""))
        assertTrue(encoded.contains("\"parentTaskId\""))

        val decoded = json.decodeFromString<WateeraBackupV3>(encoded)
        assertEquals(1, decoded.subtasks.size)
        assertEquals("Draft outline", decoded.subtasks.first().title)
        assertEquals(true, decoded.subtasks.first().isCompleted)
        assertEquals(1, decoded.habitLogs.size)
        assertEquals("hab-1", decoded.habitLogs.first().habitId)
        assertEquals(20819L, decoded.habitLogs.first().epochDay)
    }
}
