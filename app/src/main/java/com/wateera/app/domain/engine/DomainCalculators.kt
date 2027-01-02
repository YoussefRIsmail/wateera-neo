package com.wateera.app.domain.engine

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object DomainCalculators {
    private val backlinkRegex = Regex("\\[\\[([^\\[\\]]+?)\\]\\]")

    fun formatMinorUnits(minorUnits: Long, currencyCode: String): String {
        val negative = minorUnits < 0
        val absVal = abs(minorUnits)
        val major = absVal / 100
        val minor = absVal % 100
        val sign = if (negative) "-" else ""
        return String.format(Locale.US, "%s%d.%02d %s", sign, major, minor, currencyCode)
    }

    fun completionPercent(completed: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((completed.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun extractBacklinks(content: String): List<String> =
        backlinkRegex.findAll(content).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.distinct().toList()

    fun formatDualDate(date: LocalDate, isArabic: Boolean, includeHijri: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val greg = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
        if (!includeHijri) return greg
        return try {
            val hijri = HijrahDate.from(date)
            "$greg · ${DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(hijri)}"
        } catch (_: Exception) { greg }
    }

    fun formatEpochDay(epochDay: Long?, isArabic: Boolean): String {
        if (epochDay == null) return "—"
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
    }

    fun formatHourLabel(hour24: Int, isArabic: Boolean): String {
        val h = hour24.coerceIn(0, 23)
        val display = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
        val suffix = if (isArabic) (if (h < 12) "ص" else "م") else (if (h < 12) "am" else "pm")
        return "$display $suffix"
    }

    fun formatTimerMmSs(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }

    /** Parses multi-line batch capture text, stripping list bullets and blank lines. */
    fun parseBatchCaptureLines(raw: String): List<String> =
        raw.lines()
            .map { line ->
                line.trim()
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .trim()
            }
            .filter { it.isNotBlank() }

    /** Computes the safe carry-over epoch day (tomorrow) for an unfinished task. */
    fun planCarryOverEpochDay(dueEpochDay: Long?, todayEpochDay: Long): Long {
        val tomorrow = todayEpochDay + 1L
        return if (dueEpochDay == null || dueEpochDay <= todayEpochDay) tomorrow else dueEpochDay
    }
}
