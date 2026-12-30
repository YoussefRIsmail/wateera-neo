package com.wateera.app.core.util

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object DomainCalculators {
    private val backlinkRegex = Regex("\\[\\[([^\\[\\]]+?)\\]\\]")

    /** Formats minor units (e.g., 12550 piasters) to "125.50 EGP" without floating-point drift. */
    fun formatMinorUnits(minorUnits: Long, currencyCode: String): String {
        val negative = minorUnits < 0
        val absVal = abs(minorUnits)
        val major = absVal / 100
        val minor = absVal % 100
        val sign = if (negative) "-" else ""
        return String.format(Locale.US, "%s%d.%02d %s", sign, major, minor, currencyCode)
    }

    /** Transparent completion ratio percentage (0..100). */
    fun completionPercent(completed: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((completed.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    /** Extracts unique [[Wiki Backlinks]] from the full note body (no truncation). */
    fun extractBacklinks(content: String): List<String> {
        return backlinkRegex.findAll(content)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    /** Formats Gregorian date with optional built-in HijrahDate (API 26+). */
    fun formatDualDate(date: LocalDate, isArabic: Boolean, includeHijri: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val greg = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
        if (!includeHijri) return greg
        return try {
            val hijri = HijrahDate.from(date)
            val hijriStr = DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(hijri)
            "$greg · $hijriStr"
        } catch (_: Exception) {
            greg
        }
    }

    fun formatEpochDay(epochDay: Long?, isArabic: Boolean): String {
        if (epochDay == null) return "—"
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
    }

    fun formatHourLabel(hour24: Int, isArabic: Boolean): String {
        val normalized = hour24.coerceIn(0, 23)
        val displayHour = when {
            normalized == 0 -> 12
            normalized > 12 -> normalized - 12
            else -> normalized
        }
        val suffix = if (isArabic) {
            if (normalized < 12) "ص" else "م"
        } else {
            if (normalized < 12) "am" else "pm"
        }
        return "$displayHour $suffix"
    }
}
