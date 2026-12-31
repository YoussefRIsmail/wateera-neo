package com.wateera.app.domain.engine

object StreakAndAnalyticsEngine {
    fun computeCurrentStreak(
        completedEpochDays: Set<Long>,
        todayEpochDay: Long,
        freezeActive: Boolean = false,
        freezeStartEpochDay: Long = 0L
    ): Int {
        if (completedEpochDays.isEmpty()) return 0
        val effectiveAnchor = if (freezeActive && freezeStartEpochDay in 1L..todayEpochDay) {
            minOf(todayEpochDay, freezeStartEpochDay - 1L)
        } else {
            todayEpochDay
        }
        var cursor = when {
            completedEpochDays.contains(todayEpochDay) -> todayEpochDay
            completedEpochDays.contains(effectiveAnchor) -> effectiveAnchor
            completedEpochDays.contains(effectiveAnchor - 1L) -> effectiveAnchor - 1L
            else -> return 0
        }
        var streak = 0
        while (true) {
            if (completedEpochDays.contains(cursor)) {
                streak++
                cursor--
            } else if (freezeActive && freezeStartEpochDay > 0L && cursor in freezeStartEpochDay..todayEpochDay) {
                // Skip frozen days without breaking the active streak
                cursor--
            } else {
                break
            }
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
    fun heatmap28Days(countsByEpochDay: Map<Long, Int>, todayEpochDay: Long): List<Int> =
        heatmapDays(countsByEpochDay, todayEpochDay, 28)

    /** Returns N intensity levels (0..3) ending on todayEpochDay (e.g. 112 days = 16 weeks annual grid). */
    fun heatmapDays(countsByEpochDay: Map<Long, Int>, todayEpochDay: Long, days: Int = 112): List<Int> {
        return ((days - 1) downTo 0).map { offset ->
            when (countsByEpochDay[todayEpochDay - offset] ?: 0) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 3
            }
        }
    }
}
