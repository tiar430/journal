package com.tiar.journal.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.DayMarks
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Space
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// The 42 days shown for a month: 6 rows of 7, starting on your locale's first day of the week.
fun monthCells(month: YearMonth, locale: Locale = Locale.getDefault()): List<LocalDate> {
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val first = month.atDay(1)
    val offset = (first.dayOfWeek.value - firstDay.value + 7) % 7
    val start = first.minusDays(offset.toLong())
    return List(42) { start.plusDays(it.toLong()) }
}

@Composable
fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    marks: Map<LocalDate, DayMarks>,
    onSelect: (LocalDate) -> Unit,
    onMonth: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val locale = Locale.getDefault()
    val cells = monthCells(month, locale)
    val firstDay = WeekFields.of(locale).firstDayOfWeek

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
                style = type.headline.copy(color = colors.ink),
                modifier = Modifier.weight(1f),
            )
            MonthButton("Previous month", flip = false) { onMonth(-1) }
            MonthButton("Next month", flip = true) { onMonth(1) }
        }
        Spacer(Modifier.height(Space.md))
        Row {
            for (i in 0 until 7) {
                val day = DayOfWeek.of((firstDay.value - 1 + i) % 7 + 1)
                BasicText(
                    day.getDisplayName(TextStyle.SHORT, locale),
                    style = type.caption.copy(color = colors.inkSoft, textAlign = TextAlign.Center),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
        for (week in cells.chunked(7)) {
            Row {
                for (date in week) {
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == month,
                        isToday = date == today,
                        isSelected = date == selected,
                        marks = marks[date],
                        onClick = { onSelect(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthButton(label: String, flip: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // The Back arrow turned around is the forward arrow.
        JournalIcon(
            IconKind.Back,
            JournalTheme.colors.ink,
            size = 20.dp,
            modifier = Modifier.graphicsLayer { rotationZ = if (flip) 180f else 0f },
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    marks: DayMarks?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val numberColor = when {
        isSelected -> colors.paper
        inMonth -> colors.ink
        else -> colors.inkSoft.copy(alpha = 0.4f)
    }
    Column(
        modifier = modifier
            .height(54.dp)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics {
                contentDescription = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
                selected = isSelected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isSelected) colors.ink else Color.Transparent)
                .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.brass, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                date.dayOfMonth.toString(),
                style = type.body.copy(color = numberColor, textAlign = TextAlign.Center),
            )
        }
        Spacer(Modifier.height(3.dp))
        // Up to 3 dots: brass for pages, sage for tasks, rose for events.
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (marks != null && inMonth) {
                if (marks.pages > 0) Dot(colors.brass)
                if (marks.tasks > 0) Dot(colors.sage)
                if (marks.events > 0) Dot(colors.rose)
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(5.dp).clip(CircleShape).background(color))
}
