package com.wateera.app.domain.engine

object StreakAndAnalyticsEngine {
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

    fun lastSevenDaysSeries(countsByEpochDay: Map<Long, Int>, todayEpochDay: Long, maxRef: Int): List<Float> {
        val denom = maxRef.coerceAtLeast(1).toFloat()
        return (6 downTo 0).map { offset ->
            val c = countsByEpochDay[todayEpochDay - offset] ?: 0
            (0.12f + (c / denom) * 0.80f).coerceIn(0.12f, 0.95f)
        }
    }

    /** Returns 28 intensity levels (0..3) ending on todayEpochDay for the consistency heatmap. */
    fun heatmap28Days(countsByEpochDay: Map<Long, Int>, todayEpochDay: Long): List<Int> {
        return (27 downTo 0).map { offset ->
            when (val c = countsByEpochDay[todayEpochDay - offset] ?: 0) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 3
            }
        }
    }
}
