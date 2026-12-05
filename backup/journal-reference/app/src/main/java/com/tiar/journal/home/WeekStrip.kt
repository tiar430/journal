package com.tiar.journal.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Space
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

// Seven days of the current week. Today gets a brass ring.
@Composable
fun WeekStrip(today: LocalDate, modifier: Modifier = Modifier) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val locale = Locale.getDefault()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val weekStart = today.with(TemporalAdjusters.previousOrSame(firstDay))

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for (offset in 0L..6L) {
            val day = weekStart.plusDays(offset)
            val isToday = day == today
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(
                    text = day.dayOfWeek.getDisplayName(DateTextStyle.SHORT, locale),
                    style = type.caption.copy(color = colors.inkSoft),
                )
                Spacer(Modifier.height(Space.sm))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (isToday) Modifier.border(1.dp, colors.brass, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = day.dayOfMonth.toString(),
                        style = type.body.copy(
                            color = if (isToday) colors.ink else colors.inkSoft,
                            fontWeight = if (isToday) FontWeight(600) else FontWeight(400),
                        ),
                    )
                }
            }
        }
    }
}
