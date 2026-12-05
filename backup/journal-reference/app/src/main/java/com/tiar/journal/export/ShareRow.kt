package com.tiar.journal.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Space

// The 2 ways to share a page. While a file is being made, both buttons fade and wait.
@Composable
fun ShareRow(busy: Boolean, onPick: (ExportFormat) -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = Space.md)
            .padding(bottom = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        PillButton("Share as PDF", onClick = { onPick(ExportFormat.Pdf) }, enabled = !busy)
        PillButton("Share as image", onClick = { onPick(ExportFormat.Png) }, filled = false, enabled = !busy)
    }
}
