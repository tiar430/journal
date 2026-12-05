package com.tiar.journal.data.repo

import com.tiar.journal.data.db.AgendaDao
import com.tiar.journal.data.db.AgendaEntity
import com.tiar.journal.data.db.PageDao
import com.tiar.journal.reminders.ReminderRule
import com.tiar.journal.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

enum class AgendaKind { Task, Event }

data class AgendaItem(
    val id: String,
    val kind: AgendaKind,
    val title: String,
    val date: LocalDate,
    val start: LocalTime?,
    val done: Boolean,
    val remindAt: LocalDateTime?,
)

// Which dots a day shows in the month grid.
data class DayMarks(val pages: Int = 0, val tasks: Int = 0, val events: Int = 0)

// Everything on one day: tasks and events, then pages.
data class DayContent(val items: List<AgendaItem>, val pages: List<PageSummary>)

class CalendarRepository(
    private val agenda: AgendaDao,
    private val pages: PageDao,
    private val scheduler: ReminderScheduler,
) {

    // The dots for every day of a month, as one map that updates when anything changes.
    fun observeMonth(month: YearMonth): Flow<Map<LocalDate, DayMarks>> {
        val from = month.atDay(1).toString()
        val to = month.atEndOfMonth().toString()
        return combine(agenda.observeCounts(from, to), pages.observePageCounts(from, to)) { items, pageCounts ->
            val marks = mutableMapOf<LocalDate, DayMarks>()
            for (row in items + pageCounts) {
                val day = LocalDate.parse(row.date)
                val current = marks[day] ?: DayMarks()
                marks[day] = when (row.kind) {
                    AgendaKind.Task.name -> current.copy(tasks = row.count)
                    AgendaKind.Event.name -> current.copy(events = row.count)
                    else -> current.copy(pages = row.count)
                }
            }
            marks
        }
    }

    fun observeDay(day: LocalDate): Flow<DayContent> =
        combine(agenda.observeDay(day.toString()), pages.observePagesOn(day.toString())) { items, pageRows ->
            DayContent(
                items = items.map { it.toItem() },
                pages = pageRows.map { PageSummary(it.page.id, it.page.title, it.preview, it.page.createdAt) },
            )
        }

    suspend fun add(kind: AgendaKind, title: String, day: LocalDate, start: LocalTime?) {
        val now = System.currentTimeMillis()
        agenda.insert(
            AgendaEntity(
                id = UUID.randomUUID().toString(),
                kind = kind.name,
                title = title,
                date = day.toString(),
                startMinute = start?.let { it.hour * 60 + it.minute },
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    // A done task needs no reminder. Undoing it brings the reminder back if it is still ahead.
    suspend fun setDone(id: String, done: Boolean) {
        agenda.setDone(id, done, System.currentTimeMillis())
        val remindAt = agenda.get(id)?.remindAt ?: return
        if (done) scheduler.cancel(id) else if (remindAt > System.currentTimeMillis()) scheduler.schedule(id, remindAt)
    }

    suspend fun delete(id: String) {
        agenda.delete(id, System.currentTimeMillis())
        scheduler.cancel(id)
    }

    // Turns the reminder on or off. Returns false when the reminder time has already passed.
    suspend fun setReminder(id: String, on: Boolean): Boolean {
        val now = System.currentTimeMillis()
        if (!on) {
            agenda.setReminder(id, null, now)
            scheduler.cancel(id)
            return true
        }
        val item = agenda.get(id) ?: return false
        val at = reminderMillis(item)
        if (at <= now) return false
        agenda.setReminder(id, at, now)
        scheduler.schedule(id, at)
        return true
    }

    // The item behind a firing alarm, or null if it was done or deleted since.
    suspend fun reminderItem(id: String): AgendaEntity? =
        agenda.get(id)?.takeIf { !it.done && it.deletedAt == null && it.remindAt != null }

    // Sets or clears the alarm of an item that changed on your other phone.
    suspend fun refreshReminder(id: String) {
        val at = reminderItem(id)?.remindAt
        if (at != null && at > System.currentTimeMillis()) scheduler.schedule(id, at) else scheduler.cancel(id)
    }

    // Works every reminder out again from its day and time, in the current time zone.
    suspend fun rescheduleAll() {
        val now = System.currentTimeMillis()
        val yesterday = LocalDate.now().minusDays(1).toString()
        for (item in agenda.withReminders(yesterday)) {
            val at = reminderMillis(item)
            if (at != item.remindAt) agenda.setReminder(item.id, at, now)
            if (at > now) scheduler.schedule(item.id, at)
        }
    }

    private fun reminderMillis(item: AgendaEntity): Long {
        val start = item.startMinute?.let { LocalTime.of(it / 60, it % 60) }
        return ReminderRule.timeFor(LocalDate.parse(item.date), start)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    private fun AgendaEntity.toItem() = AgendaItem(
        id = id,
        kind = AgendaKind.entries.firstOrNull { it.name == kind } ?: AgendaKind.Task,
        title = title,
        date = LocalDate.parse(date),
        start = startMinute?.let { LocalTime.of(it / 60, it % 60) },
        done = done,
        remindAt = remindAt?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) },
    )
}
