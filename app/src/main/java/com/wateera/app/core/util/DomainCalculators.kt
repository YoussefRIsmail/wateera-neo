package com.wateera.app.core.util

import kotlin.math.roundToInt

object DomainCalculators {
    /** Formats minor units (e.g., 12550 piasters) to "125.50 EGP" without floating-point drift. */
    fun formatMinorUnits(minorUnits: Long, currencyCode: String): String {
        val negative = minorUnits < 0
        val absVal = kotlin.math.abs(minorUnits)
        val major = absVal / 100
        val minor = absVal % 100
        val sign = if (negative) "-" else ""
        return "%s%d.%02d %s".format(sign, major, minor, currencyCode)
    }

    /** Transparent completion ratio percentage (0..100). */
    fun completionPercent(completed: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((completed.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
}
