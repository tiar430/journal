package com.tiar.journal.data.repo

import java.time.LocalTime

// Reads a time at the start of what you type: "9:30 Dentist" or "14.00 Call Rina".
// Returns the time, or null, and the words after it.
object AgendaInput {
    private val leadingTime = Regex("""^(\d{1,2})[:.](\d{2})\s+(.+)$""")

    fun parse(input: String): Pair<LocalTime?, String> {
        val text = input.trim()
        val match = leadingTime.matchEntire(text) ?: return null to text
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        if (hour > 23 || minute > 59) return null to text
        return LocalTime.of(hour, minute) to match.groupValues[3].trim()
    }
}
