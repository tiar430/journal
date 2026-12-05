package com.tiar.journal.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tiar.journal.designsystem.BrassOrnament
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Reveal
import com.tiar.journal.designsystem.RuledCard
import com.tiar.journal.designsystem.Space
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    contentPadding: PaddingValues = PaddingValues(),
    today: LocalDate = LocalDate.now(),
    now: LocalTime = LocalTime.now(),
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val locale = Locale.getDefault()

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(contentPadding)
                .padding(horizontal = Space.xl, vertical = Space.xxl),
        ) {
            Reveal(order = 0) {
                Column {
                    BasicText(
                        text = today.format(DateTimeFormatter.ofPattern("EEEE", locale)).uppercase(locale),
                        style = type.label.copy(color = colors.inkSoft),
                    )
                    Spacer(Modifier.height(Space.sm))
                    BasicText(
                        text = today.format(DateTimeFormatter.ofPattern("d MMMM", locale)),
                        style = type.display.copy(color = colors.ink),
                    )
                    Spacer(Modifier.height(Space.md))
                    BasicText(
                        text = greetingFor(now),
                        style = type.body.copy(color = colors.inkSoft),
                    )
                }
            }

            Spacer(Modifier.height(Space.xl))
            Reveal(order = 1) { BrassOrnament() }

            Spacer(Modifier.height(Space.xl))
            Reveal(order = 2) { WeekStrip(today) }

            Spacer(Modifier.height(Space.xxl))
            Reveal(order = 3) { TodayPageCard() }

            Spacer(Modifier.height(Space.xl))
            Reveal(order = 4) { SyncSection() }
        }
    }
}

@Composable
private fun TodayPageCard() {
    val colors = JournalTheme.colors
    val type = JournalTheme.type

    RuledCard(Modifier.fillMaxWidth()) {
        BasicText(
            text = "TODAY'S PAGE",
            style = type.label.copy(color = colors.inkSoft),
        )
        Spacer(Modifier.height(Space.md))
        BasicText(
            text = "Your page is still blank",
            style = type.headline.copy(color = colors.ink),
        )
        Spacer(Modifier.height(Space.sm))
        BasicText(
            text = "Start from a template or write freely. Nothing here needs to be perfect.",
            style = type.body.copy(color = colors.inkSoft),
        )
        Spacer(Modifier.height(Space.xl))
        PillButton(
            text = "Choose a template",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Space.md))
        PillButton(
            text = "Blank page",
            onClick = {},
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun greetingFor(time: LocalTime): String = when (time.hour) {
    in 4..11 -> "Good morning. Begin with one small intention."
    in 12..17 -> "Good afternoon. Pause and check in with yourself."
    else -> "Good evening. Let the day settle onto paper."
}
