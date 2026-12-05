package com.tiar.journal.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.BlockType
import com.tiar.journal.designsystem.BrassOrnament
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalColors
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Motion
import com.tiar.journal.designsystem.Space
import com.tiar.journal.photos.PhotoImage
import kotlinx.coroutines.launch

// Catches a new line typed into a heading, checklist item, bullet or title. It removes
// the new line and everything after it, then hands both halves to onEnter.
class EnterToSplit(private val onEnter: (head: String, tail: String) -> Unit) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence()
        val index = text.indexOf('\n')
        if (index < 0) return
        val head = text.substring(0, index)
        val tail = text.substring(index + 1)
        delete(index, length)
        onEnter(head, tail)
    }
}

@Composable
fun BlockRow(block: EditorBlock, viewModel: PageEditorViewModel, drag: BlockDrag) {
    val focusRequester = remember { FocusRequester() }

    // Moves the cursor here when the ViewModel asks for this block.
    LaunchedEffect(viewModel.focusRequest) {
        if (viewModel.focusRequest == block.id) {
            focusRequester.requestFocus()
            viewModel.focusRequest = null
        }
    }

    when (block.type) {
        BlockType.Divider -> DividerBlock(block, viewModel, focusRequester, drag)
        BlockType.Photo -> PhotoBlock(block, viewModel, focusRequester, drag)
        else -> TextBlock(block, viewModel, focusRequester, drag)
    }
}

@Composable
private fun TextBlock(block: EditorBlock, viewModel: PageEditorViewModel, focusRequester: FocusRequester, drag: BlockDrag) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }

    // The new block is added after the current edit finishes, so the two never collide.
    val splitter = remember(block.id) {
        EnterToSplit { head, tail -> scope.launch { viewModel.onEnter(block.id, head, tail) } }
    }

    val baseStyle = if (block.type == BlockType.Heading) type.headline else type.body
    val style = if (block.type == BlockType.Check && block.checked) {
        baseStyle.copy(color = colors.inkSoft, textDecoration = TextDecoration.LineThrough)
    } else {
        baseStyle.copy(color = colors.ink)
    }
    val placeholder = when (block.type) {
        BlockType.Heading -> "Heading"
        BlockType.Check -> "To do"
        BlockType.Bullet -> "List item"
        else -> "Write here, or pick a block below"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (block.type == BlockType.Heading) Space.lg else Space.xs, bottom = Space.xs),
    ) {
        when (block.type) {
            BlockType.Check -> {
                CheckCircle(block.checked, onToggle = { viewModel.toggle(block.id) })
                Spacer(Modifier.width(Space.md))
            }
            BlockType.Bullet -> {
                Box(Modifier.padding(top = 10.dp).size(5.dp).background(colors.brass, CircleShape))
                Spacer(Modifier.width(Space.md))
            }
            else -> Unit
        }
        BasicTextField(
            state = block.text,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) viewModel.focusedId = block.id
                },
            textStyle = style,
            cursorBrush = SolidColor(colors.brass),
            inputTransformation = if (block.type == BlockType.Text) null else splitter,
            decorator = { field ->
                Box {
                    if (focused && block.text.text.isEmpty()) {
                        BasicText(placeholder, style = baseStyle.copy(color = colors.inkSoft.copy(alpha = 0.55f)))
                    }
                    field()
                }
            },
        )
        // The grip shows on the block you are in, and stays while you drag it.
        if (focused || drag.draggingId == block.id) {
            DragHandle(block, viewModel, drag)
        } else {
            Spacer(Modifier.width(32.dp))
        }
    }
}

// A round checkbox. Done items fill with sage and show a paper check mark.
@Composable
private fun CheckCircle(checked: Boolean, onToggle: () -> Unit) {
    val colors = JournalTheme.colors
    val haptics = LocalHapticFeedback.current
    val fill by animateColorAsState(
        targetValue = if (checked) colors.sage else Color.Transparent,
        animationSpec = Motion.gentle(),
        label = "check-fill",
    )
    Canvas(
        modifier = Modifier
            .padding(top = 1.dp)
            .size(22.dp)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onToggle()
            }
            .semantics {
                contentDescription = "Done"
                stateDescription = if (checked) "Checked" else "Not checked"
            },
    ) {
        drawCheckCircle(checked, fill, colors)
    }
}

// The circle, its fill and the check mark. The export draws the same circle.
fun DrawScope.drawCheckCircle(checked: Boolean, fill: Color, colors: JournalColors) {
    val stroke = 1.5.dp.toPx()
    drawCircle(fill, radius = size.minDimension / 2)
    drawCircle(if (checked) colors.sage else colors.inkSoft, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
    if (checked) {
        val u = size.minDimension / 22f
        drawLine(colors.paper, Offset(6.5f * u, 11.5f * u), Offset(9.5f * u, 14.5f * u), stroke, StrokeCap.Round)
        drawLine(colors.paper, Offset(9.5f * u, 14.5f * u), Offset(15.5f * u, 8f * u), stroke, StrokeCap.Round)
    }
}

// A brass ornament. Tap it to select it, then the toolbar can delete it.
@Composable
private fun DividerBlock(block: EditorBlock, viewModel: PageEditorViewModel, focusRequester: FocusRequester, drag: BlockDrag) {
    val colors = JournalTheme.colors
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.md)
            .clip(RoundedCornerShape(Space.md))
            .background(if (focused) colors.rule.copy(alpha = 0.6f) else Color.Transparent)
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) viewModel.focusedId = block.id
            }
            .focusable()
            .clickable(interactionSource = null, indication = null) { focusRequester.requestFocus() }
            .padding(vertical = Space.md),
        contentAlignment = Alignment.Center,
    ) {
        BrassOrnament()
        if (focused || drag.draggingId == block.id) {
            Box(Modifier.align(Alignment.CenterEnd)) {
                DragHandle(block, viewModel, drag)
            }
        }
    }
    Spacer(Modifier.height(Space.xs))
}

// A photo at full page width. Tap it to select it, then drag the grip or delete it from the toolbar.
@Composable
private fun PhotoBlock(block: EditorBlock, viewModel: PageEditorViewModel, focusRequester: FocusRequester, drag: BlockDrag) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(Space.md)
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.sm)
            .clip(shape)
            .then(if (focused) Modifier.border(2.dp, colors.brass, shape) else Modifier)
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) viewModel.focusedId = block.id
            }
            .focusable()
            .clickable(interactionSource = null, indication = null) { focusRequester.requestFocus() },
    ) {
        PhotoImage(path = block.text.text.toString(), modifier = Modifier.fillMaxWidth())
        if (focused || drag.draggingId == block.id) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(Space.sm)
                    .background(colors.paperRaised.copy(alpha = 0.9f), CircleShape),
            ) {
                DragHandle(block, viewModel, drag)
            }
        }
    }
}

// Drag this to move the block. The block follows your finger and lands where you let go.
@Composable
private fun DragHandle(block: EditorBlock, viewModel: PageEditorViewModel, drag: BlockDrag) {
    val colors = JournalTheme.colors
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .pointerInput(block.id) {
                detectDragGestures(
                    onDragStart = {
                        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        drag.start(block.id)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        drag.dragBy(amount.y)
                    },
                    onDragEnd = {
                        drag.finish(viewModel.blocks.map { it.id }, viewModel::move)
                        haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    },
                    onDragCancel = { drag.cancel() },
                )
            }
            .semantics { contentDescription = "Move block" },
        contentAlignment = Alignment.Center,
    ) {
        JournalIcon(IconKind.Grip, colors.inkSoft, size = 18.dp)
    }
}
