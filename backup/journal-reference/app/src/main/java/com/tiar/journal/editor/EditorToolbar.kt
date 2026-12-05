package com.tiar.journal.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiar.journal.data.repo.BlockType
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.SerifText
import com.tiar.journal.designsystem.Space

// The floating tools. Formatting appears above the block tools while the cursor is in text.
@Composable
fun EditorToolbar(viewModel: PageEditorViewModel, onAddPhoto: () -> Unit, modifier: Modifier = Modifier) {
    val focused = viewModel.blocks.firstOrNull { it.id == viewModel.focusedId }
    val stickerMode = viewModel.selectedSticker != null
    val canFormat = focused != null && focused.type.hasText && !stickerMode

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        AnimatedVisibility(
            visible = canFormat,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            if (focused != null) FormatRow(focused, viewModel)
        }
        if (stickerMode) {
            StickerTools(viewModel)
        } else {
            BlockRowTools(viewModel, focused?.type, onAddPhoto)
        }
    }
}

@Composable
private fun FormatRow(block: EditorBlock, viewModel: PageEditorViewModel) {
    val colors = JournalTheme.colors
    val body = JournalTheme.type.body.copy(color = colors.ink, fontSize = 16.sp)
    ToolPanel {
        ToolButton("Bold", selected = block.text.hasMark(Mark.Bold), onClick = { viewModel.toggleMark(Mark.Bold) }) {
            BasicText("B", style = body.copy(fontWeight = FontWeight.Bold))
        }
        ToolButton("Italic", selected = block.text.hasMark(Mark.Italic), onClick = { viewModel.toggleMark(Mark.Italic) }) {
            BasicText("I", style = body.copy(fontFamily = SerifText, fontStyle = FontStyle.Italic))
        }
        ToolButton("Underline", selected = block.text.hasMark(Mark.Underline), onClick = { viewModel.toggleMark(Mark.Underline) }) {
            BasicText("U", style = body.copy(textDecoration = TextDecoration.Underline))
        }
        ToolButton("Highlight", selected = block.text.hasMark(Mark.Highlight), onClick = { viewModel.toggleMark(Mark.Highlight) }) {
            BasicText("ab", style = body.copy(background = Mark.Highlight.style.background))
        }
    }
}

@Composable
private fun BlockRowTools(viewModel: PageEditorViewModel, current: BlockType?, onAddPhoto: () -> Unit) {
    val colors = JournalTheme.colors
    ToolPanel {
        ToolButton("Add paragraph", selected = false, onClick = viewModel::addText) {
            JournalIcon(IconKind.Plus, colors.ink, size = 20.dp)
        }
        ToolButton("Paragraph", selected = current == BlockType.Text, onClick = { viewModel.changeType(BlockType.Text) }) {
            BasicText("Aa", style = JournalTheme.type.body.copy(color = colors.ink, fontSize = 15.sp))
        }
        ToolButton("Heading", selected = current == BlockType.Heading, onClick = { viewModel.changeType(BlockType.Heading) }) {
            BasicText("H", style = JournalTheme.type.title.copy(color = colors.ink, fontFamily = SerifText))
        }
        ToolButton("Checklist", selected = current == BlockType.Check, onClick = { viewModel.changeType(BlockType.Check) }) {
            JournalIcon(IconKind.Task, colors.ink, size = 20.dp)
        }
        ToolButton("Bullet list", selected = current == BlockType.Bullet, onClick = { viewModel.changeType(BlockType.Bullet) }) {
            JournalIcon(IconKind.Bullet, colors.ink, size = 20.dp)
        }
        ToolButton("Divider", selected = false, onClick = viewModel::addDivider) {
            JournalIcon(IconKind.Divider, colors.brass, size = 20.dp)
        }
        ToolButton("Add photo", selected = false, onClick = onAddPhoto) {
            JournalIcon(IconKind.Photo, colors.ink, size = 20.dp)
        }
        ToolButton("Delete block", selected = false, onClick = viewModel::deleteFocused) {
            JournalIcon(IconKind.Trash, colors.inkSoft, size = 20.dp)
        }
    }
}

// While a sticker is selected, the block tools make room for these.
@Composable
private fun StickerTools(viewModel: PageEditorViewModel) {
    val colors = JournalTheme.colors
    ToolPanel {
        Box(Modifier.height(40.dp).padding(horizontal = Space.sm), contentAlignment = Alignment.Center) {
            BasicText("Drag, pinch, twist", style = JournalTheme.type.caption.copy(color = colors.inkSoft))
        }
        ToolButton("Delete sticker", selected = false, onClick = viewModel::deleteSticker) {
            JournalIcon(IconKind.Trash, colors.inkSoft, size = 20.dp)
        }
        ToolButton("Done", selected = false, onClick = { viewModel.selectSticker(null) }) {
            JournalIcon(IconKind.Task, colors.brass, size = 22.dp)
        }
    }
}

// The raised pill both rows sit in. On a narrow screen the tools scroll sideways.
@Composable
private fun ToolPanel(content: @Composable () -> Unit) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .shadow(elevation = 12.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(colors.paperRaised)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        content()
    }
}

// One 40 dp tool. clickable without focus keeps the keyboard open while you tap it.
@Composable
private fun ToolButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = JournalTheme.colors
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.rule.copy(alpha = 0.7f) else Color.Transparent)
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
