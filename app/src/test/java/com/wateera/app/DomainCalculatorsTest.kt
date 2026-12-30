package com.wateera.app

import com.wateera.app.core.util.DomainCalculators
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
