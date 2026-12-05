package com.tiar.journal.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// A calm, centered message for screens that have nothing to show yet.
@Composable
fun EmptyStateScreen(
    eyebrow: String,
    title: String,
    body: String,
    icon: IconKind,
    contentPadding: PaddingValues = PaddingValues(),
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(contentPadding)
            .padding(horizontal = Space.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Reveal(order = 0) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .border(1.dp, colors.brass, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    JournalIcon(icon, colors.ink, size = 28.dp)
                }
            }
            Spacer(Modifier.height(Space.xl))
            Reveal(order = 1) {
                BasicText(eyebrow, style = type.label.copy(color = colors.inkSoft))
            }
            Spacer(Modifier.height(Space.sm))
            Reveal(order = 2) {
                BasicText(title, style = type.headline.copy(color = colors.ink, textAlign = TextAlign.Center))
            }
            Spacer(Modifier.height(Space.md))
            Reveal(order = 3) {
                BasicText(body, style = type.body.copy(color = colors.inkSoft, textAlign = TextAlign.Center))
            }
            if (actionLabel != null) {
                Spacer(Modifier.height(Space.xl))
                Reveal(order = 4) {
                    PillButton(text = actionLabel, onClick = onAction)
                }
            }
        }
    }
}
