package com.tiar.journal.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A pill button that shrinks a little under your finger and gives a light haptic tick.
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    val colors = JournalTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = Motion.press(),
        label = "pill-press",
    )
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(shape)
            .then(
                if (filled) Modifier.background(colors.ink)
                else Modifier.border(1.dp, colors.ink.copy(alpha = 0.35f), shape)
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(horizontal = Space.xl, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = JournalTheme.type.label.copy(
                color = if (filled) colors.paper else colors.ink,
                letterSpacing = 0.4.sp,
            ),
        )
    }
}

// Two brass lines with a small diamond between them.
@Composable
fun BrassOrnament(modifier: Modifier = Modifier) {
    val brass = JournalTheme.colors.brass
    Canvas(modifier.size(width = 72.dp, height = 12.dp)) { drawBrassOrnament(brass) }
}

// A brass line with a diamond in the middle, filling the space it gets. The export draws it too.
fun DrawScope.drawBrassOrnament(brass: Color) {
    val stroke = 1.dp.toPx()
    val d = 4.dp.toPx()
    val cx = size.width / 2
    val cy = size.height / 2
    drawLine(brass, Offset(0f, cy), Offset(cx - d * 2, cy), stroke)
    drawLine(brass, Offset(cx + d * 2, cy), Offset(size.width, cy), stroke)
    val diamond = Path().apply {
        moveTo(cx, cy - d)
        lineTo(cx + d, cy)
        lineTo(cx, cy + d)
        lineTo(cx - d, cy)
        close()
    }
    drawPath(diamond, brass)
}

// Fades content in and lifts it 24 dp. A higher order starts a little later.
@Composable
fun Reveal(
    order: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, Motion.gentle(delayMillis = order * 90))
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 24.dp.toPx()
        },
    ) {
        content()
    }
}

// Any content that shrinks slightly and ticks when you tap it, such as a notebook cover or a page card.
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = Motion.press(),
        label = "pressable",
    )
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
    ) {
        content()
    }
}
