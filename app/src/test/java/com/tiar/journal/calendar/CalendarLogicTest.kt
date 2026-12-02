package com.tiar.journal.calendar

import com.tiar.journal.data.repo.AgendaInput
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

class CalendarLogicTest {
	@Test
	fun monthStartsOnTheLocaleFirstDay() {
		val december = YearMonth.of(2026, 12)
		val monday = monthCells(december, Locale.UK)
		assertEquals(LocalDate.of(2026, 11, 30), monday.first())
		assertEquals(DayOfWeek.MONDAY, monday.first().dayOfWeek)
		val sunday = monthCells(december, Locale.US)
		assertEquals(LocalDate.of(2026, 11, 29), sunday.first())
		assertEquals(42, sunday.size)
		assertEquals(LocalDate.of(2027, 1, 9), sunday.last())
	}

	@Test
	fun aTimeAtTheStartIsRead() {
		assertEquals(LocalTime.of(9, 30) to "Dentist", AgendaInput.parse("9:30 Dentist"))
		assertEquals(LocalTime.of(14, 0) to "Call Rina", AgendaInput.parse(" 14.00 Call Rina "))
		assertEquals(null to "Pay electricity", AgendaInput.parse("Pay electricity"))
		assertEquals(null to "25:00 party", AgendaInput.parse("25:00 party"))
		assertEquals(null to "9:30", AgendaInput.parse("9:30"))
	}
}
