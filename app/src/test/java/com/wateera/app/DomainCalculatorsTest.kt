package com.wateera.app

import com.wateera.app.core.util.DomainCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainCalculatorsTest {
    @Test
    fun formatMinorUnits_handlesPositiveAndNegativeWithoutFloatError() {
        assertEquals("125.50 EGP", DomainCalculators.formatMinorUnits(12550L, "EGP"))
        assertEquals("-4.05 USD", DomainCalculators.formatMinorUnits(-405L, "USD"))
        assertEquals("0.00 SAR", DomainCalculators.formatMinorUnits(0L, "SAR"))
    }

    @Test
    fun completionPercent_handlesZeroTotalSafely() {
        assertEquals(0, DomainCalculators.completionPercent(0, 0))
        assertEquals(81, DomainCalculators.completionPercent(17, 21))
        assertEquals(100, DomainCalculators.completionPercent(5, 5))
    }

    @Test
    fun extractBacklinks_parsesFullContentWithoutTruncation() {
        val text = "See [[Daily Momentum]] and [[Room Migration]] plus duplicate [[Daily Momentum]]."
        assertEquals(listOf("Daily Momentum", "Room Migration"), DomainCalculators.extractBacklinks(text))
    }

    @Test
    fun formatHourLabel_localizesArabicAndEnglish() {
        assertEquals("9 am", DomainCalculators.formatHourLabel(9, isArabic = false))
        assertEquals("2 pm", DomainCalculators.formatHourLabel(14, isArabic = false))
        assertEquals("9 ص", DomainCalculators.formatHourLabel(9, isArabic = true))
        assertEquals("2 م", DomainCalculators.formatHourLabel(14, isArabic = true))
    }

    @Test
    fun formatDualDate_includesHijriSeparatorWhenEnabled() {
        val result = DomainCalculators.formatDualDate(LocalDate.of(2026, 12, 30), isArabic = false, includeHijri = true)
        assertTrue(result.contains("·"))
    }

    @Test
    fun appUpdateChecker_comparesSemanticVersionsAccurately() {
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v1.1.0", "1.0.0"))
        assertTrue(com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("1.2", "1.1.9"))
        assertEquals(false, com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("v1.1.0", "1.1.0"))
        assertEquals(false, com.wateera.app.core.update.AppUpdateChecker.isNewerVersion("1.0.9", "1.1.0"))
    }
}
