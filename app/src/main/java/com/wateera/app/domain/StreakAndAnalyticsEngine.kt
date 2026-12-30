package com.wateera.app.domain

object StreakAndAnalyticsEngine {
    /** Calculates consecutive active days ending today or yesterday from unique epoch days. */
    fun computeCurrentStreak(completedEpochDays: Set<Long>, todayEpochDay: Long): Int {
        if (completedEpochDays.isEmpty()) return 0
        var cursor = when {
            completedEpochDays.contains(todayEpochDay) -> todayEpochDay
            completedEpochDays.contains(todayEpochDay - 1L) -> todayEpochDay - 1L
            else -> return 0
        }
        var streak = 0
        while (completedEpochDays.contains(cursor)) {
            streak++
            cursor--
        }
        return streak
    }

    /** Returns 7 normalized floats (0.1f..0.95f) for the last 7 days based on completed counts. */
    fun lastSevenDaysSeries(countsByEpochDay: Map<Long, Int>, todayEpochDay: Long, maxRef: Int): List<Float> {
        val denom = maxRef.coerceAtLeast(1).toFloat()
        return (6 downTo 0).map { offset ->
            val c = countsByEpochDay[todayEpochDay - offset] ?: 0
            (0.12f + (c / denom) * 0.80f).coerceIn(0.12f, 0.95f)
        }
    }
}
