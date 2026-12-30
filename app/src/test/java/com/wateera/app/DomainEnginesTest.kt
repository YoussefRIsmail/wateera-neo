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
}
