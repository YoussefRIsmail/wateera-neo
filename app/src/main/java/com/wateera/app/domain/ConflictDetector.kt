package com.wateera.app.domain

data class TimeSlot(val id: String, val epochDay: Long, val startMinute: Int, val endMinute: Int)

object ConflictDetector {
    /** Returns IDs of all events that overlap with at least one other event on the same day. */
    fun findOverlappingIds(slots: List<TimeSlot>): Set<String> {
        val conflicts = mutableSetOf<String>()
        val byDay = slots.groupBy { it.epochDay }
        byDay.values.forEach { daySlots ->
            val sorted = daySlots.sortedBy { it.startMinute }
            for (i in sorted.indices) {
                for (j in i + 1 until sorted.size) {
                    if (sorted[j].startMinute < sorted[i].endMinute) {
                        conflicts.add(sorted[i].id)
                        conflicts.add(sorted[j].id)
                    } else {
                        break
                    }
                }
            }
        }
        return conflicts
    }
}
