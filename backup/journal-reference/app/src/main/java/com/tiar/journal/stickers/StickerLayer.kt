package com.tiar.journal.stickers

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Space
import com.tiar.journal.editor.EditorSticker
import com.tiar.journal.editor.PageEditorViewModel

// The stickers on top of the writing. The layer is as big as the page, so it scrolls with it.
// While a sticker is selected the layer takes every touch: drag to move it,
// pinch to resize it, twist 2 fingers to turn it, tap empty paper to finish.
@Composable
fun StickerLayer(viewModel: PageEditorViewModel, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    val selected = viewModel.selectedSticker
    val gestures = if (selected == null) {
        Modifier
    } else {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    viewModel.tapStickers(tap.x / size.width, tap.y / size.width)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, turn ->
                    val width = size.width.toFloat()
                    viewModel.transformSticker(pan.x / width, pan.y / width, zoom, turn, maxY = size.height / width)
                }
            }
    }

    BoxWithConstraints(modifier.then(gestures)) {
        val pageWidth = maxWidth
        viewModel.stickers.forEach { sticker ->
            key(sticker.id) {
                PlacedSticker(sticker, pageWidth, selected = sticker.id == selected, canSelect = selected == null) {
                    focus.clearFocus()
                    viewModel.selectSticker(sticker.id)
                }
            }
        }
    }
}

// One sticker at its place on the page. The brass frame turns with it.
@Composable
private fun PlacedSticker(
    sticker: EditorSticker,
    pageWidth: Dp,
    selected: Boolean,
    canSelect: Boolean,
    onSelect: () -> Unit,
) {
    val colors = JournalTheme.colors
    val side = pageWidth * sticker.size
    StickerArt(
        kind = sticker.kind,
        modifier = Modifier
            .offset(x = pageWidth * sticker.x - side / 2, y = pageWidth * sticker.y - side / 2)
            .size(side)
            .graphicsLayer { rotationZ = sticker.rotation }
            .then(if (selected) Modifier.border(1.5.dp, colors.brass, RoundedCornerShape(Space.sm)) else Modifier)
            .then(if (canSelect) Modifier.clickable(interactionSource = null, indication = null, onClick = onSelect) else Modifier)
            .semantics { contentDescription = "${sticker.kind.name} sticker" },
    )
}
