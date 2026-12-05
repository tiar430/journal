package com.tiar.journal.notebooks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.CoverStyle
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.designsystem.EmptyStateScreen
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.Space

@Composable
fun NotebooksScreen(contentPadding: PaddingValues, onOpenNotebook: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel { NotebooksViewModel(app.container.notebooks) }
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }

    val list = notebooks
    when {
        // The first read takes a few milliseconds. Show only the paper meanwhile.
        list == null -> Unit

        list.isEmpty() && !creating -> EmptyStateScreen(
            eyebrow = "NOTEBOOKS",
            title = "Your shelf is empty",
            body = "Journals and planners will rest here, each with its own cover.",
            icon = IconKind.Notebook,
            contentPadding = contentPadding,
            actionLabel = "New notebook",
            onAction = { creating = true },
        )

        else -> NotebookShelf(
            notebooks = list,
            creating = creating,
            onStartCreate = { creating = true },
            onCreate = { title, cover ->
                viewModel.create(title, cover)
                creating = false
            },
            onCancel = { creating = false },
            onOpenNotebook = onOpenNotebook,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun NotebookShelf(
    notebooks: List<Notebook>,
    creating: Boolean,
    onStartCreate: () -> Unit,
    onCreate: (String, CoverStyle) -> Unit,
    onCancel: () -> Unit,
    onOpenNotebook: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            modifier = Modifier.widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.xxl,
                bottom = contentPadding.calculateBottomPadding() + Space.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        BasicText("NOTEBOOKS", style = type.label.copy(color = colors.inkSoft))
                        Spacer(Modifier.height(Space.sm))
                        BasicText("Your shelf", style = type.display.copy(color = colors.ink))
                        Spacer(Modifier.height(Space.xs))
                        BasicText(
                            text = if (notebooks.size == 1) "1 notebook" else "${notebooks.size} notebooks",
                            style = type.body.copy(color = colors.inkSoft),
                        )
                    }
                    if (!creating) {
                        PillButton(text = "New", onClick = onStartCreate, filled = false)
                    }
                }
            }

            item(key = "new-notebook", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedVisibility(
                    visible = creating,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    NewNotebookCard(
                        onCreate = onCreate,
                        onCancel = onCancel,
                        modifier = Modifier.padding(bottom = Space.sm),
                    )
                }
            }

            items(notebooks, key = { it.id }) { notebook ->
                Pressable(onClick = { onOpenNotebook(notebook.id) }, modifier = Modifier.animateItem()) {
                    NotebookCover(notebook)
                }
            }
        }
    }
}
