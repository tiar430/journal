package com.tiar.journal.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tiar.journal.JournalApp
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme

// Shows a saved photo. Coil reads the file off the main thread and keeps recent photos in memory.
@Composable
fun PhotoImage(
    path: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth,
) {
    val app = LocalContext.current.applicationContext as JournalApp
    val file = remember(path) { app.container.photos.file(path) }
    // A page from your other phone names a photo file that only that phone has.
    if (!remember(path) { file.exists() }) {
        MissingPhoto(modifier)
        return
    }
    AsyncImage(
        model = file,
        contentDescription = "Photo",
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
private fun MissingPhoto(modifier: Modifier) {
    val colors = JournalTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 160.dp)
            // The colour of the ruled lines, so the empty frame shows on paper and on cards.
            .background(colors.rule.copy(alpha = 0.6f))
            .semantics { contentDescription = "Photo on your other phone" },
        contentAlignment = Alignment.Center,
    ) {
        JournalIcon(IconKind.Photo, colors.inkSoft, size = 24.dp)
    }
}
