package com.tiar.journal.templates

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale

// Words in {{ }} that change into real values when you create a page.
//   {{date}}            Monday, 30 November
//   {{date:d MMM}}      30 Nov, any DateTimeFormatter pattern
//   {{week}}            49, the week number
//   {{weekday:1}}       Monday of this week, 1 is Monday and 7 is Sunday
//   {{weekday:7:EEE d}} Sun 6, with your own pattern
//   {{prompt:2}}        the second line of the template's prompts
object Placeholders {
    private val token = Regex("""\{\{(\w+)(?::([^}]*))?\}\}""")
    private const val DATE_PATTERN = "EEEE, d MMMM"
    private const val WEEKDAY_PATTERN = "EEEE, d MMM"

    fun fill(text: String, today: LocalDate, prompts: List<String>, locale: Locale = Locale.getDefault()): String =
        token.replace(text) { match ->
            val name = match.groupValues[1]
            val arg = match.groupValues[2]
            when (name) {
                "date" -> today.format(DateTimeFormatter.ofPattern(arg.ifEmpty { DATE_PATTERN }, locale))
                "week" -> today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString()
                "weekday" -> {
                    val day = arg.substringBefore(":").toInt()
                    val pattern = arg.substringAfter(":", "").ifEmpty { WEEKDAY_PATTERN }
                    today.with(DayOfWeek.of(day)).format(DateTimeFormatter.ofPattern(pattern, locale))
                }
                "prompt" -> prompts[arg.toInt() - 1]
                else -> match.value
            }
        }

    // Every placeholder problem in one template. The validation test fails on any of them.
    fun check(template: Template): List<String> {
        val problems = mutableListOf<String>()
        val texts = listOf(template.pageTitle) + template.blocks.mapNotNull { it.text }
        for (text in texts) {
            for (match in token.findAll(text)) {
                val name = match.groupValues[1]
                val arg = match.groupValues[2]
                val problem = when (name) {
                    "date" -> if (arg.isNotEmpty() && !validPattern(arg)) "bad date pattern in ${match.value}" else null
                    "week" -> if (arg.isNotEmpty()) "{{week}} takes no value" else null
                    "weekday" -> {
                        val day = arg.substringBefore(":").toIntOrNull()
                        val pattern = arg.substringAfter(":", "")
                        when {
                            day == null || day !in 1..7 -> "${match.value} needs a day from 1 to 7"
                            pattern.isNotEmpty() && !validPattern(pattern) -> "bad date pattern in ${match.value}"
                            else -> null
                        }
                    }
                    "prompt" -> {
                        val number = arg.toIntOrNull()
                        if (number == null || number !in 1..template.prompts.size) {
                            "${match.value} has no matching line in prompts"
                        } else {
                            null
                        }
                    }
                    else -> "unknown placeholder ${match.value}"
                }
                if (problem != null) problems += problem
            }
            // Braces that the pattern did not read, such as {{date or {{ week }}
            if (token.replace(text, "").contains("{{")) problems += "unclosed or misspelled {{ in \"$text\""
        }
        return problems
    }

    private fun validPattern(pattern: String): Boolean =
        try {
            DateTimeFormatter.ofPattern(pattern)
            true
        } catch (e: IllegalArgumentException) {
            false
        }
}
