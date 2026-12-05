package com.tiar.journal.notebooks

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.CoverStyle
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Motion
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.RuledCard
import com.tiar.journal.designsystem.Space

// An inline card where you name a notebook and pick its cover.
// The same card edits a notebook you already have, filled with its name and cover.
@Composable
fun NewNotebookCard(
    onCreate: (String, CoverStyle) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    heading: String = "NEW NOTEBOOK",
    action: String = "Create Notebook",
    initialTitle: String = "",
    initialCover: CoverStyle = CoverStyle.Ink,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val title = rememberTextFieldState(initialTitle)
    var cover by rememberSaveable { mutableStateOf(initialCover) }
    val focus = remember { FocusRequester() }
    val submit = {
        val name = title.text.toString()
        if (name.isNotBlank()) onCreate(name, cover)
    }

    // Opens the keyboard as soon as the card appears.
    LaunchedEffect(Unit) {
        focus.requestFocus()
    }

    RuledCard(modifier.fillMaxWidth()) {
        BasicText(heading, style = type.label.copy(color = colors.inkSoft))
        Spacer(Modifier.height(Space.md))
        BasicTextField(
            state = title,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
            textStyle = type.headline.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.brass),
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = InputTransformation.maxLengthTrim(60),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { submit() },
            decorator = { field ->
                Box {
                    if (title.text.isEmpty()) {
                        BasicText("Give it a name", style = type.headline.copy(color = colors.inkSoft.copy(alpha = 0.6f)))
                    }
                    field()
                }
            },
        )
        Spacer(Modifier.height(Space.xl))
        BasicText("COVER", style = type.label.copy(color = colors.inkSoft))
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CoverStyle.entries.forEach { style ->
                CoverSwatch(style = style, selected = style == cover, onClick = { cover = style })
            }
        }
        Spacer(Modifier.height(Space.xl))
        PillButton(
            text = action,
            onClick = submit,
            enabled = title.text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Space.md))
        PillButton(
            text = "Cancel",
            onClick = onCancel,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// One round color sample. The chosen one gets a brass ring.
@Composable
private fun CoverSwatch(style: CoverStyle, selected: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(
        targetValue = if (selected) JournalTheme.colors.brass else Color.Transparent,
        animationSpec = Motion.gentle(),
        label = "swatch-ring",
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .border(1.5.dp, ring, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(coverColors(style).fill)
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = "${style.name} cover" },
    )
}
