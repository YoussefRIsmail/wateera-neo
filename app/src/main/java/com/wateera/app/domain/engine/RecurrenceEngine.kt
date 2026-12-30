package com.wateera.app.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate

enum class RecurrenceRule { NONE, DAILY, WEEKDAYS, WEEKLY, MONTHLY, YEARLY }

object RecurrenceEngine {
    fun nextOccurrence(fromEpochDay: Long, ruleName: String): Long? {
        val rule = runCatching { RecurrenceRule.valueOf(ruleName) }.getOrDefault(RecurrenceRule.NONE)
        if (rule == RecurrenceRule.NONE) return null
        val base = LocalDate.ofEpochDay(fromEpochDay)
        val next = when (rule) {
            RecurrenceRule.DAILY -> base.plusDays(1)
            RecurrenceRule.WEEKDAYS -> {
                var c = base.plusDays(1)
                while (c.dayOfWeek == DayOfWeek.FRIDAY || c.dayOfWeek == DayOfWeek.SATURDAY) c = c.plusDays(1)
                c
            }
            RecurrenceRule.WEEKLY -> base.plusWeeks(1)
            RecurrenceRule.MONTHLY -> base.plusMonths(1)
            RecurrenceRule.YEARLY -> base.plusYears(1)
            RecurrenceRule.NONE -> return null
        }
        return next.toEpochDay()
    }
}
