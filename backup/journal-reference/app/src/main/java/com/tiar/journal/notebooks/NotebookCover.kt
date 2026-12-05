package com.tiar.journal.notebooks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.CoverStyle
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.designsystem.CoverColors
import com.tiar.journal.designsystem.CoverPalette
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Space
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun coverColors(style: CoverStyle): CoverColors = when (style) {
    CoverStyle.Ink -> CoverPalette.Ink
    CoverStyle.Sage -> CoverPalette.Sage
    CoverStyle.Rose -> CoverPalette.Rose
    CoverStyle.Brass -> CoverPalette.Brass
    CoverStyle.Linen -> CoverPalette.Linen
}

// A notebook drawn as a closed book: spine on the left, elastic band on the right.
@Composable
fun NotebookCover(notebook: Notebook, modifier: Modifier = Modifier) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val cover = coverColors(notebook.cover)
    val shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 14.dp, bottomEnd = 14.dp)
    val created = Instant.ofEpochMilli(notebook.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()

    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .shadow(elevation = 10.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(cover.fill)
                .border(1.dp, colors.rule, shape)
                .drawBehind {
                    drawRect(CoverPalette.shade, size = Size(10.dp.toPx(), size.height))
                    val band = size.width - 18.dp.toPx()
                    drawLine(CoverPalette.shade, Offset(band, 0f), Offset(band, size.height), 3.dp.toPx())
                }
                .padding(start = 22.dp, end = 30.dp, top = Space.lg, bottom = Space.lg),
        ) {
            BasicText(
                text = notebook.title,
                style = type.title.copy(color = cover.title),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart),
            )
            if (notebook.locked) {
                JournalIcon(IconKind.Lock, cover.title, modifier = Modifier.align(Alignment.TopEnd), size = 20.dp)
            }
        }
        Spacer(Modifier.height(Space.sm))
        BasicText(
            text = created.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())),
            style = type.caption.copy(color = colors.inkSoft),
        )
    }
}
