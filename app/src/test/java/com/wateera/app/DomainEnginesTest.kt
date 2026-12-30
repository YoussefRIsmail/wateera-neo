package com.wateera.app

import com.wateera.app.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DomainEnginesTest {
    @Test
    fun recurrenceEngine_computesNextOccurrencesSafely() {
        val wed = LocalDate.of(2026, 12, 30).toEpochDay()
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(), RecurrenceEngine.nextOccurrence(wed, "DAILY"))
        assertEquals(LocalDate.of(2027, 1, 6).toEpochDay(), RecurrenceEngine.nextOccurrence(wed, "WEEKLY"))
        assertEquals(LocalDate.of(2027, 1, 30).toEpochDay(), RecurrenceEngine.nextOccurrence(wed, "MONTHLY"))
        assertNull(RecurrenceEngine.nextOccurrence(wed, "NONE"))
    }

    @Test
    fun conflictDetector_flagsOverlappingSlotsOnSameDayOnly() {
        val slots = listOf(
            TimeSlot("a", 100L, 540, 630),
            TimeSlot("b", 100L, 600, 660),
            TimeSlot("c", 100L, 700, 760),
            TimeSlot("d", 101L, 540, 630)
        )
        assertEquals(setOf("a", "b"), ConflictDetector.findOverlappingIds(slots))
    }

    @Test
    fun streakEngine_computesConsecutiveDaysAndSeries() {
        val today = 20000L
        val streak = StreakAndAnalyticsEngine.computeCurrentStreak(setOf(today, today - 1, today - 2, today - 5), today)
        assertEquals(3, streak)
        val series = StreakAndAnalyticsEngine.lastSevenDaysSeries(mapOf(today to 4), today, 4)
        assertEquals(7, series.size)
        assertTrue(series.last() > series.first())
    }

    @Test
    fun domainCalculators_formatsMoneyBacklinksHoursAndHijri() {
        assertEquals("125.50 EGP", DomainCalculators.formatMinorUnits(12550L, "EGP"))
        assertEquals("-4.05 USD", DomainCalculators.formatMinorUnits(-405L, "USD"))
        assertEquals(listOf("Alpha", "Beta"), DomainCalculators.extractBacklinks("Link [[Alpha]] and [[Beta]] and [[Alpha]]."))
        assertEquals("2 م", DomainCalculators.formatHourLabel(14, isArabic = true))
        assertTrue(DomainCalculators.formatDualDate(LocalDate.of(2026, 12, 30), isArabic = false, includeHijri = true).contains("·"))
    }

    @Test
    fun appUpdateChecker_comparesSemanticVersionsAccurately() {
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v2.1.0", "2.0.0"))
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("2.0.1", "2.0.0"))
        assertFalse(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v2.0.0", "2.0.0"))
        assertFalse(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("1.9.9", "2.0.0"))
    }
}
