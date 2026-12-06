package com.tiar.journal.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.AgendaItem
import com.tiar.journal.data.repo.AgendaKind
import com.tiar.journal.data.repo.DayContent
import com.tiar.journal.data.repo.PageSummary
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// The selected day: add a task or event, tick tasks off, open the pages written that day.
@Composable
fun DayPanel(
    date: LocalDate,
    content: DayContent?,
    onAdd: (AgendaKind, String) -> Boolean,
    onDone: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onReminder: (AgendaItem) -> Unit,
    onOpenPage: (String) -> Unit,
    onWritePage: () -> Unit,
    modifier: Modifier = Modifier,
    newTask: Boolean = false,
    onNewTaskShown: () -> Unit = {},
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        BasicText(
            date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
            style = type.title.copy(color = colors.ink),
        )
        QuickAdd(onAdd, newTask, onNewTaskShown)
        Spacer(Modifier.height(Space.xs))

        val items = content?.items.orEmpty()
        val pages = content?.pages.orEmpty()
        if (content != null && items.isEmpty() && pages.isEmpty()) {
            BasicText("Nothing on this day yet.", style = type.body.copy(color = colors.inkSoft))
        }
        items.forEach { item -> AgendaRow(item, onDone, onDelete, onReminder) }

        if (pages.isNotEmpty()) {
            Spacer(Modifier.height(Space.sm))
            BasicText("PAGES", style = type.label.copy(color = colors.inkSoft))
            pages.forEach { page -> PageRow(page) { onOpenPage(page.id) } }
        }
        Spacer(Modifier.height(Space.sm))
        PillButton(
            text = "Write a daily page for this day",
            onClick = onWritePage,
            modifier = Modifier.fillMaxWidth(),
            filled = false,
        )
    }
}

// Task or Event, then a line to type in. "9:30 Dentist" adds a time.
@Composable
private fun QuickAdd(
	onAdd: (AgendaKind, String) -> Boolean,
	newTask: Boolean,
	onNewTaskShown: () -> Unit,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val state = rememberTextFieldState()
    var kindName by rememberSaveable { mutableStateOf(AgendaKind.Task.name) }
    val kind = AgendaKind.valueOf(kindName)
    val submit = { if (onAdd(kind, state.text.toString())) state.clearText() }
    val shape = RoundedCornerShape(16.dp)
    val focus = remember { FocusRequester() }

    // New task from the quick actions: Task is chosen and the cursor waits in the field.
    LaunchedEffect(newTask) {
    	if (newTask) {
    		kindName = AgendaKind.Task.name
    		focus.requestFocus()
    		onNewTaskShown()
    	}
    }

    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        AgendaKind.entries.forEach { choice ->
            KindChip(choice, selected = choice == kind) { kindName = choice.name }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.paperRaised)
            .border(1.dp, colors.rule, shape)
            .padding(start = Space.lg, end = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            state = state,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .padding(vertical = Space.md)
                .semantics { contentDescription = "New ${kind.name.lowercase()}" },
            textStyle = type.body.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.brass),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { submit() },
            decorator = { field ->
                Box {
                    if (state.text.isEmpty()) {
                        val hint = if (kind == AgendaKind.Task) "Add a task" else "9:30 Dentist"
                        BasicText(hint, style = type.body.copy(color = colors.inkSoft.copy(alpha = 0.6f)))
                    }
                    field()
                }
            },
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.brass)
                .clickable(onClick = submit)
                .semantics { contentDescription = "Add" },
            contentAlignment = Alignment.Center,
        ) {
            JournalIcon(IconKind.Plus, colors.onBrass, size = 18.dp)
        }
    }
}

@Composable
private fun KindChip(kind: AgendaKind, selected: Boolean, onClick: () -> Unit) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    val accent = if (kind == AgendaKind.Task) colors.sage else colors.rose
    Pressable(onClick = onClick) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(if (selected) accent.copy(alpha = 0.25f) else colors.paperRaised)
                .border(1.dp, if (selected) accent else colors.rule, shape)
                .padding(horizontal = Space.lg, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(Space.sm))
            BasicText(kind.name, style = JournalTheme.type.body.copy(color = colors.ink))
        }
    }
}

// A task has a circle you tick. An event has a rose bar and its time.
@Composable
private fun AgendaRow(
    item: AgendaItem,
    onDone: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onReminder: (AgendaItem) -> Unit,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    val time = item.start?.format(timeFormat)
    // A done task has no active reminder, so its time is not shown.
    val reminder = item.remindAt?.takeIf { !item.done }?.format(timeFormat)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.kind == AgendaKind.Task) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (item.done) colors.sage else colors.paperRaised)
                    .border(1.5.dp, if (item.done) colors.sage else colors.inkSoft, CircleShape)
                    .clickable { onDone(item.id, !item.done) }
                    .semantics { contentDescription = if (item.done) "Undo ${item.title}" else "Done ${item.title}" },
            )
        } else {
            Box(Modifier.size(width = 4.dp, height = 28.dp).clip(RoundedCornerShape(2.dp)).background(colors.rose))
        }
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            BasicText(
                item.title,
                style = type.body.copy(
                    color = if (item.done) colors.inkSoft else colors.ink,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOfNotNull(
                time ?: if (item.kind == AgendaKind.Event) "All day" else null,
                reminder?.let { "Reminder $it" },
            )
            if (details.isNotEmpty()) {
                BasicText(details.joinToString("  ·  "), style = type.caption.copy(color = colors.inkSoft))
            }
        }
        // Brass when a reminder is set. Done tasks need none, so the bell hides.
        if (!item.done) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(interactionSource = null, indication = null) { onReminder(item) }
                    .semantics {
                        contentDescription = if (reminder != null) "Remove reminder for ${item.title}" else "Remind me about ${item.title}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                JournalIcon(IconKind.Bell, if (reminder != null) colors.brass else colors.inkSoft.copy(alpha = 0.6f), size = 18.dp)
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clickable(interactionSource = null, indication = null) { onDelete(item.id) }
                .semantics { contentDescription = "Delete ${item.title}" },
            contentAlignment = Alignment.Center,
        ) {
            JournalIcon(IconKind.Trash, colors.inkSoft.copy(alpha = 0.6f), size = 18.dp)
        }
    }
}

@Composable
private fun PageRow(page: PageSummary, onClick: () -> Unit) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val shape = RoundedCornerShape(16.dp)
    Pressable(onClick = onClick, modifier = Modifier.semantics { contentDescription = "Open ${page.title.ifBlank { "Untitled page" }}" }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.paperRaised)
                .padding(horizontal = Space.lg, vertical = Space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(colors.brass))
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                BasicText(page.title.ifBlank { "Untitled page" }, style = type.title.copy(color = colors.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!page.preview.isNullOrBlank()) {
                    BasicText(page.preview, style = type.caption.copy(color = colors.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
