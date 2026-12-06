package com.tiar.journal.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.tiar.journal.JournalApp
import com.tiar.journal.calendar.CalendarScreen
import com.tiar.journal.designsystem.Motion
import com.tiar.journal.designsystem.PaperSurface
import com.tiar.journal.designsystem.Space
import com.tiar.journal.editor.PageEditorScreen
import com.tiar.journal.home.HomeScreen
import com.tiar.journal.lock.NotebookGate
import com.tiar.journal.lock.PageGate
import com.tiar.journal.notebooks.NotebookScreen
import com.tiar.journal.notebooks.NotebooksScreen
import com.tiar.journal.templates.TemplatePickerScreen
import com.tiar.journal.templates.TemplatePreviewScreen
import com.tiar.journal.templates.TemplatesScreen
import kotlinx.coroutines.launch

private val BarHeight = 68.dp
private val RailWidth = 76.dp
private val RailHeight = 380.dp

// The frame around every screen: paper, navigation, quick actions.
@Composable
fun AppShell() {
    val backStack = rememberNavBackStack(TodayRoute)
    var actionsOpen by rememberSaveable { mutableStateOf(false) }
    // True from New task until the Calendar has put the cursor in its field.
    var newTaskRequest by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val app = LocalContext.current.applicationContext as JournalApp
    val quick = viewModel {
    	QuickActionsViewModel(
    		app.container.notebooks,
    		app.container.pages,
    		app.container.templates
    	)
    }
    val scope = rememberCoroutineScope()
    // The open tab is the top-level route nearest the top of the stack, so a notebook
    // or a page opened from Notebooks keeps the Notebooks tab selected.
    val current = backStack.asReversed()
        .firstNotNullOfOrNull { key -> TopLevel.entries.firstOrNull { it.route == key } } ?: TopLevel.Today
    // The editor hides the bar so you can write without distraction.
    val showBar = backStack.lastOrNull() !is PageRoute

    val select: (TopLevel) -> Unit = { item ->
        actionsOpen = false
        if (item != current) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            // Today is home base. Back from any other tab returns to Today.
            backStack.removeAll { it != TodayRoute }
            if (item != TopLevel.Today) backStack.add(item.route)
        } else {
            // Tapping the open tab again goes back to its first screen.
            while (backStack.size > 1 && backStack.last() != item.route) backStack.removeLastOrNull()
        }
    }

    val onQuickAction: (QuickAction) -> Unit = { action ->
    	actionsOpen = false
    	scope.launch {
    		val openNotebook = backStack.asReversed().firstNotNullOfOrNull { (it as? NotebookRoute)?.notebookId }
    		when (action) {
    			QuickAction.NewTask -> {
    				select(TopLevel.Calendar)
    				newTaskRequest = true
    			}
    			QuickAction.NewPage, QuickAction.BrainDump -> {
    				val notebookId = quick.targetNotebook(openNotebook)
    				when {
    					notebookId == null -> select(TopLevel.Notebooks)
    					action == QuickAction.NewPage -> backStack.add(TemplatePickerRoute(notebookId))
    					else -> quick.brainDump(notebookId)?.let { id ->
    						backStack.add(PageRoute(id))
    					}
    				}
    			}
    		}
    	}
    }

    PaperSurface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val screenPadding = if (wide) PaddingValues() else PaddingValues(bottom = BarHeight + Space.lg)

            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                modifier = if (wide && showBar) Modifier.padding(start = RailWidth + Space.lg) else Modifier,
                transitionSpec = { calmEnter() togetherWith calmExit() },
                popTransitionSpec = { calmEnter() togetherWith calmExit() },
                entryProvider = entryProvider {
                    entry<TodayRoute> {
                        HomeScreen(contentPadding = screenPadding)
                    }
                    entry<CalendarRoute> {
                        CalendarScreen(
                        	contentPadding = screenPadding,
                        	onOpenPage = { id -> backStack.add(PageRoute(id)) },
                        	newTask = newTaskRequest,
                        	onNewTaskShown = { newTaskRequest = false },
                        )
                    }
                    entry<NotebooksRoute> {
                        NotebooksScreen(
                            contentPadding = screenPadding,
                            onOpenNotebook = { id -> backStack.add(NotebookRoute(id)) },
                        )
                    }
                    entry<NotebookRoute> { key ->
                    	NotebookGate(key.notebookId, onBack = { backStack.removeLastOrNull() }) {
                        	NotebookScreen(
                            	notebookId = key.notebookId,
                            	contentPadding = screenPadding,
                            	onOpenPage = { id -> backStack.add(PageRoute(id)) },
                            	onNewPage = { backStack.add(TemplatePickerRoute(key.notebookId)) },
                            	onBack = { backStack.removeLastOrNull() },
                        	)
                        }
                    }
                    entry<TemplatePickerRoute> { key ->
                    	TemplatePickerScreen(
                    		notebookId = key.notebookId,
                    		contentPadding = screenPadding,
                    		onCreated = { id ->
                    			// The new page replaces the picker, so Back returns to the notebook.
                    			backStack.removeLastOrNull()
                    			backStack.add(PageRoute(id))
                    		},
                    		onBack = { backStack.removeLastOrNull() },
                    	)
                    }
                    entry<PageRoute> { key ->
                    	PageGate(key.pageId, onBack = { backStack.removeLastOrNull() }) {
                        	PageEditorScreen(
                            	pageId = key.pageId,
                            	onBack = { backStack.removeLastOrNull() },
                        	)
                        }
                    }
                    entry<TemplatesRoute> {
                    	TemplatesScreen(
                    		contentPadding = screenPadding,
                    		onOpen = { id -> backStack.add(TemplatePreviewRoute(id)) },
                    	)
                    }
                    entry<TemplatePreviewRoute> { key ->
						TemplatePreviewScreen(
							templateId = key.templateId,
							contentPadding = screenPadding,
							onCreated = { id ->
								backStack.removeLastOrNull()
								backStack.add(PageRoute(id))
							},
							onBack = { backStack.removeLastOrNull() },
						)
                    }
                },
            )

            QuickActionsLayer(
                open = actionsOpen,
                onDismiss = { actionsOpen = false },
                onAction = onQuickAction,
                menuModifier = if (wide) {
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = RailWidth + Space.xxl)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = BarHeight + Space.xl)
                },
            )

            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(if (wide) Alignment.CenterStart else Alignment.BottomCenter),
                enter = fadeIn(Motion.gentle()),
                exit = fadeOut(tween(150)),
            ) {
                JournalNavBar(
                    current = current,
                    onSelect = select,
                    actionsOpen = actionsOpen,
                    onToggleActions = { actionsOpen = !actionsOpen },
                    vertical = wide,
                    modifier = if (wide) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                            .padding(start = Space.lg)
                            .width(RailWidth)
                            .height(RailHeight)
                    } else {
                        Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = Space.lg, vertical = Space.md)
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .height(BarHeight)
                    },
                )
            }
        }
    }
}

// Screens fade in and settle a few pixels upward. The old screen fades out quickly.
private fun calmEnter(): EnterTransition =
    fadeIn(tween(360, delayMillis = 60, easing = Motion.CalmEasing)) +
        slideInVertically(tween(420, easing = Motion.CalmEasing)) { it / 40 }

private fun calmExit(): ExitTransition = fadeOut(tween(160))
