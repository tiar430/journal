package com.tiar.journal.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Motion

// One component, two shapes: a floating bar on phones, a floating rail on wide screens.
@Composable
fun JournalNavBar(
    current: TopLevel,
    onSelect: (TopLevel) -> Unit,
    actionsOpen: Boolean,
    onToggleActions: () -> Unit,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(28.dp)

    BoxWithConstraints(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(colors.paperRaised),
    ) {
        // The bar has 5 equal slots. The soft highlight slides to the selected slot.
        val slotSize = if (vertical) maxHeight / 5 else maxWidth / 5
        val target = slotSize * current.slot
        val offset by animateDpAsState(target, Motion.press(), label = "nav-indicator")
        val indicator = if (vertical) {
            Modifier.offset(y = offset).fillMaxWidth().height(slotSize)
        } else {
            Modifier.offset(x = offset).fillMaxHeight().width(slotSize)
        }
        Box(
            indicator
                .padding(6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.rule.copy(alpha = 0.6f)),
        )

        if (vertical) {
            Column(Modifier.fillMaxSize()) {
                NavSlots(current, onSelect, actionsOpen, onToggleActions, Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                NavSlots(current, onSelect, actionsOpen, onToggleActions, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

// Emits the 5 slots into whichever Row or Column calls it.
@Composable
private fun NavSlots(
    current: TopLevel,
    onSelect: (TopLevel) -> Unit,
    actionsOpen: Boolean,
    onToggleActions: () -> Unit,
    slotModifier: Modifier,
) {
    NavItem(TopLevel.Today, current == TopLevel.Today, { onSelect(TopLevel.Today) }, slotModifier)
    NavItem(TopLevel.Calendar, current == TopLevel.Calendar, { onSelect(TopLevel.Calendar) }, slotModifier)
    Box(slotModifier, contentAlignment = Alignment.Center) {
        QuickActionButton(open = actionsOpen, onClick = onToggleActions)
    }
    NavItem(TopLevel.Notebooks, current == TopLevel.Notebooks, { onSelect(TopLevel.Notebooks) }, slotModifier)
    NavItem(TopLevel.Templates, current == TopLevel.Templates, { onSelect(TopLevel.Templates) }, slotModifier)
}

@Composable
private fun NavItem(
    item: TopLevel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = JournalTheme.colors
    val tint by animateColorAsState(
        targetValue = if (selected) colors.ink else colors.inkSoft,
        animationSpec = Motion.gentle(),
        label = "nav-tint",
    )
    Column(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = null,
            indication = null,
            role = Role.Tab,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        JournalIcon(item.icon, tint, size = 22.dp)
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = item.label,
            style = JournalTheme.type.caption.copy(color = tint),
            maxLines = 1,
        )
    }
}
