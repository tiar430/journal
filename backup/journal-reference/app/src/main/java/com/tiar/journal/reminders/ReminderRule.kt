package com.tiar.journal.reminders

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// When a reminder fires: 10 minutes before a timed item, 08:00 on the day of an all-day item.
object ReminderRule {
    const val MINUTES_BEFORE = 10L
    val ALL_DAY_TIME: LocalTime = LocalTime.of(8, 0)

    fun timeFor(date: LocalDate, start: LocalTime?): LocalDateTime =
        if (start != null) date.atTime(start).minusMinutes(MINUTES_BEFORE) else date.atTime(ALL_DAY_TIME)
}
