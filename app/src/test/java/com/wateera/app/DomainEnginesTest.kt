package com.wateera.app

import com.wateera.app.domain.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DomainEnginesTest {
    @Test fun recurrenceEngine_computesNextDates() {
        val wed = LocalDate.of(2026, 12, 30).toEpochDay()
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(), RecurrenceEngine.nextOccurrence(wed, "DAILY"))
        assertEquals(LocalDate.of(2027, 1, 6).toEpochDay(), RecurrenceEngine.nextOccurrence(wed, "WEEKLY"))
        assertNull(RecurrenceEngine.nextOccurrence(wed, "NONE"))
    }

    @Test fun conflictDetector_detectsSameDayOverlaps() {
        val slots = listOf(TimeSlot("a", 10L, 540, 630), TimeSlot("b", 10L, 600, 660), TimeSlot("c", 10L, 700, 760))
        assertEquals(setOf("a", "b"), ConflictDetector.findOverlappingIds(slots))
    }

    @Test fun streakAndHeatmap_computeAccurately() {
        val today = 20000L
        assertEquals(3, StreakAndAnalyticsEngine.computeCurrentStreak(setOf(today, today - 1, today - 2), today))
        val hm = StreakAndAnalyticsEngine.heatmap28Days(mapOf(today to 3, today - 1 to 1), today)
        assertEquals(28, hm.size)
        assertEquals(3, hm.last())
        assertEquals(1, hm[26])
    }

    @Test fun domainCalculators_formatsMoneyTimerBacklinksAndHijri() {
        assertEquals("125.50 EGP", DomainCalculators.formatMinorUnits(12550L, "EGP"))
        assertEquals("25:00", DomainCalculators.formatTimerMmSs(1500))
        assertEquals(listOf("Alpha", "Beta"), DomainCalculators.extractBacklinks("[[Alpha]] and [[Beta]]"))
        assertTrue(DomainCalculators.formatDualDate(LocalDate.of(2026, 12, 30), isArabic = false, includeHijri = true).contains("·"))
    }

    @Test fun appUpdateChecker_comparesSemanticVersionsAccurately() {
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v3.1.0", "3.0.0"))
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("3.0.1", "3.0.0"))
        assertFalse(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v3.0.0", "3.0.0"))
        assertFalse(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("2.9.9", "3.0.0"))
    }

    @Test fun batchCapture_parsesBulletsAndSkipsBlanks() {
        val raw = "  - Buy milk \n\n * Read chapter 2\n• Call mom\n   \nWrite notes  "
        assertEquals(
            listOf("Buy milk", "Read chapter 2", "Call mom", "Write notes"),
            DomainCalculators.parseBatchCaptureLines(raw)
        )
    }

    @Test fun smartCarryOver_movesUnfinishedTodayOrOverdueToTomorrow() {
        val today = 20000L
        assertEquals(today + 1L, DomainCalculators.planCarryOverEpochDay(null, today))
        assertEquals(today + 1L, DomainCalculators.planCarryOverEpochDay(today, today))
        assertEquals(today + 1L, DomainCalculators.planCarryOverEpochDay(today - 3L, today))
        assertEquals(today + 5L, DomainCalculators.planCarryOverEpochDay(today + 5L, today))
    }

    @Test fun pauseStreakProtection_preservesStreakAcrossFrozenDays() {
        val today = 20000L
        val completed = setOf(today - 3L, today - 4L, today - 5L)
        assertEquals(0, StreakAndAnalyticsEngine.computeCurrentStreak(completed, today, freezeActive = false))
        assertEquals(
            3,
            StreakAndAnalyticsEngine.computeCurrentStreak(
                completedEpochDays = completed,
                todayEpochDay = today,
                freezeActive = true,
                freezeStartEpochDay = today - 2L
            )
        )
    }
}
