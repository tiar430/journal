package com.tiar.journal.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tiar.journal.data.repo.AgendaInput
import com.tiar.journal.data.repo.AgendaKind
import com.tiar.journal.data.repo.CalendarRepository
import com.tiar.journal.data.repo.DayContent
import com.tiar.journal.data.repo.DayMarks
import com.tiar.journal.data.repo.NotebookRepository
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.templates.TemplateCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val calendar: CalendarRepository,
    private val notebooks: NotebookRepository,
    private val pages: PageRepository,
    private val templates: TemplateCatalog,
    today: LocalDate = LocalDate.now(),
) : ViewModel() {

    val month = MutableStateFlow(YearMonth.from(today))
    val selected = MutableStateFlow(today)

    // flatMapLatest stops watching the old month as soon as you move to another one.
    val marks: StateFlow<Map<LocalDate, DayMarks>> = month
        .flatMapLatest { calendar.observeMonth(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val day: StateFlow<DayContent?> = selected
        .flatMapLatest { calendar.observeDay(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun showMonth(delta: Long) {
        month.value = month.value.plusMonths(delta)
    }

    fun select(date: LocalDate) {
        selected.value = date
        month.value = YearMonth.from(date)
    }

    // Returns false when there is nothing to add, so the field keeps your text.
    fun add(kind: AgendaKind, input: String): Boolean {
        val (start, title) = AgendaInput.parse(input)
        if (title.isBlank()) return false
        viewModelScope.launch { calendar.add(kind, title, selected.value, start) }
        return true
    }

    fun setDone(id: String, done: Boolean) {
        viewModelScope.launch { calendar.setDone(id, done) }
    }

    fun delete(id: String) {
        viewModelScope.launch { calendar.delete(id) }
    }

    // False when the reminder time has already passed.
    suspend fun setReminder(id: String, on: Boolean): Boolean = calendar.setReminder(id, on)

    // A Daily page for the selected day, in your first notebook without a lock. Null when there is none.
    suspend fun writeDailyPage(): String? {
        val notebook = notebooks.observeNotebooks().first().firstOrNull { !it.locked } ?: return null
        val daily = templates.all().firstOrNull { it.id == DAILY_TEMPLATE } ?: return null
        val date = selected.value
        return pages.createFromTemplate(notebook.id, daily, today = date, pinTo = date)
    }

    private companion object {
        const val DAILY_TEMPLATE = "daily-base"
    }
}
