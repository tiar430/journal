package com.tiar.journal.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Motion
import com.tiar.journal.designsystem.Space

enum class QuickAction(val label: String, val icon: IconKind) {
    BrainDump("Brain dump", IconKind.BrainDump),
    NewTask("New task", IconKind.Task),
    NewPage("New page", IconKind.Page),
}

// The brass button in the middle of the bar. The plus turns 45 degrees into a close mark.
@Composable
fun QuickActionButton(
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JournalTheme.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rotation by animateFloatAsState(if (open) 45f else 0f, Motion.press(), label = "fab-rotation")
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, Motion.press(), label = "fab-press")

    Box(
        modifier = modifier
            .size(52.dp)
            .graphicsLayer {
                rotationZ = rotation
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(CircleShape)
            .background(colors.brass)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .semantics { contentDescription = if (open) "Close quick actions" else "Open quick actions" },
        contentAlignment = Alignment.Center,
    ) {
        JournalIcon(IconKind.Plus, colors.onBrass, size = 24.dp)
    }
}

// A veil over the screen plus 3 action pills that rise from the button.
// It is a BoxScope extension so it can align itself inside the app shell.
@Composable
fun BoxScope.QuickActionsLayer(
    open: Boolean,
    onDismiss: () -> Unit,
    onAction: (QuickAction) -> Unit,
    menuModifier: Modifier,
) {
    val colors = JournalTheme.colors

    AnimatedVisibility(
        visible = open,
        enter = fadeIn(Motion.gentle()),
        exit = fadeOut(tween(200)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.paper.copy(alpha = 0.88f))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        )
    }

    Column(
        modifier = menuModifier,
        verticalArrangement = Arrangement.spacedBy(Space.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val count = QuickAction.entries.size
        QuickAction.entries.forEachIndexed { index, action ->
            // The pill closest to the button appears first.
            val delay = (count - 1 - index) * 45
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(240, delayMillis = delay)) +
                    slideInVertically(spring(dampingRatio = 0.7f, stiffness = 380f)) { it } +
                    scaleIn(tween(240, delayMillis = delay), initialScale = 0.9f),
                exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                ActionPill(action) { onAction(action) }
            }
        }
    }

    // While the menu is open, the system back gesture closes it instead of leaving the screen.
    BackHandler(enabled = open, onBack = onDismiss)
}

@Composable
private fun ActionPill(action: QuickAction, onClick: () -> Unit) {
    val colors = JournalTheme.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .width(196.dp)
            .shadow(elevation = 10.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(colors.paperRaised)
            .clickable(interactionSource = null, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(horizontal = Space.xl, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JournalIcon(action.icon, colors.brass, size = 20.dp)
        Spacer(Modifier.width(Space.md))
        BasicText(action.label, style = JournalTheme.type.body.copy(color = colors.ink))
    }
}
