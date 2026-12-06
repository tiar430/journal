package com.tiar.journal.calendar

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.AgendaItem
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Space
import kotlinx.coroutines.launch
import java.time.LocalDate

// The Calendar tab: the month on top and the chosen day below, or side by side on a wide screen.
@Composable
fun CalendarScreen(
	contentPadding: PaddingValues,
	onOpenPage: (String) -> Unit,
	newTask: Boolean = false,
	onNewTaskShown: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel {
        CalendarViewModel(app.container.calendar, app.container.notebooks, app.container.pages, app.container.templates)
    }
    val month by viewModel.month.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val marks by viewModel.marks.collectAsStateWithLifecycle()
    val day by viewModel.day.collectAsStateWithLifecycle()
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    var notice by remember { mutableStateOf<String?>(null) }
    var pendingReminder by remember { mutableStateOf<AgendaItem?>(null) }

    // New task from the quick actions: the task goes on today.
    LaunchedEffect(newTask) {
    	if (newTask) viewModel.select(today)
    }

    val context = LocalContext.current
    val remind: (AgendaItem) -> Unit = { item ->
    	scope.launch {
    		notice = if (viewModel.setReminder(item.id, true)) null else "That reminder time has already passed."
    	}
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    	pendingReminder?.let { item -> if (granted) remind(item) }
    	if (!granted) notice = "Notifications are off for this app. Turn them on in Settings to get reminders."
    	pendingReminder = null
    }
    val onReminder: (AgendaItem) -> Unit = { item ->
    	when {
    		item.remindAt != null -> scope.launch {
    			viewModel.setReminder(item.id, false) }
    		ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED -> remind(item)
    		else -> {
    			pendingReminder = item
    			askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    		}
    	}
    }

    val writePage: () -> Unit = {
        scope.launch {
            val id = viewModel.writeDailyPage()
            if (id != null) onOpenPage(id) else notice = "The daily page goes into your first notebook without a lock. Make one in Notebooks first."
        }
    }

    val grid: @Composable (Modifier) -> Unit = { modifier ->
        MonthGrid(
            month = month,
            selected = selected,
            today = today,
            marks = marks,
            onSelect = viewModel::select,
            onMonth = viewModel::showMonth,
            modifier = modifier,
        )
    }
    val panel: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            DayPanel(
                date = selected,
                content = day,
                onAdd = viewModel::add,
                onDone = viewModel::setDone,
                onDelete = viewModel::delete,
                onReminder = onReminder,
                onOpenPage = onOpenPage,
                onWritePage = writePage,
                newTask = newTask,
                onNewTaskShown = onNewTaskShown,
            )
            notice?.let {
                Spacer(Modifier.height(Space.sm))
                BasicText(it, style = type.caption.copy(color = colors.inkSoft))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= 600.dp
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 960.dp else 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.xl)
                .padding(top = Space.xl, bottom = contentPadding.calculateBottomPadding() + Space.xxl),
        ) {
            BasicText("CALENDAR", style = type.label.copy(color = colors.brass))
            Spacer(Modifier.height(Space.md))
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                    grid(Modifier.weight(1f))
                    panel(Modifier.weight(1f))
                }
            } else {
                grid(Modifier.fillMaxWidth())
                Spacer(Modifier.height(Space.xl))
                panel(Modifier.fillMaxWidth())
            }
        }
    }
}
