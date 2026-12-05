package com.tiar.journal.templates

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PageBackground
import com.tiar.journal.designsystem.Space
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TemplatePickerViewModel(
    private val notebookId: String,
    catalog: TemplateCatalog,
    private val pages: PageRepository,
) : ViewModel() {

    val templates: StateFlow<List<Template>?> = flow { emit(catalog.all()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun createBlank(): String = pages.createPage(notebookId)

    suspend fun create(template: Template): String = pages.createFromTemplate(notebookId, template)
}

// Shown after New page: a blank page first, then every template by category.
@Composable
fun TemplatePickerScreen(
    notebookId: String,
    contentPadding: PaddingValues,
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel(key = "picker-$notebookId") {
        TemplatePickerViewModel(notebookId, app.container.templates, app.container.pages)
    }
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val today = remember { LocalDate.now() }
    // Stops a second tap from creating a second page while the first is written.
    var busy by remember { mutableStateOf(false) }

    val pick: (suspend () -> String) -> Unit = { create ->
        if (!busy) {
            busy = true
            scope.launch { onCreated(create()) }
        }
    }

    val list = templates ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 260.dp),
            modifier = Modifier.widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.sm,
                bottom = contentPadding.calculateBottomPadding() + Space.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(interactionSource = null, indication = null, onClick = onBack)
                            .semantics { contentDescription = "Back" },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        JournalIcon(IconKind.Back, colors.ink, size = 22.dp)
                    }
                    Spacer(Modifier.height(Space.md))
                    BasicText("NEW PAGE", style = type.label.copy(color = colors.brass))
                    Spacer(Modifier.height(Space.xs))
                    BasicText("Choose your paper", style = type.display.copy(color = colors.ink))
                    Spacer(Modifier.height(Space.xs))
                    BasicText(
                        "Start blank or from a template. Everything stays editable.",
                        style = type.body.copy(color = colors.inkSoft),
                    )
                }
            }

            item(key = "blank") {
                TemplateCard(
                    title = "Blank page",
                    description = "One empty paragraph. Shape it as you go.",
                    background = PageBackground.Plain,
                    pageTitle = "Untitled page",
                    blocks = emptyList(),
                    onClick = { pick { viewModel.createBlank() } },
                )
            }

            for (category in TemplateCategory.entries) {
                val inCategory = list.filter { it.category == category }
                if (inCategory.isEmpty()) continue
                item(key = "section-${category.folder}", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.padding(top = Space.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(category.label.uppercase(), style = type.label.copy(color = colors.inkSoft))
                        Spacer(Modifier.width(Space.sm))
                        BasicText("${inCategory.size}", style = type.label.copy(color = colors.brass))
                    }
                }
                items(inCategory, key = { it.id }) { template ->
                    TemplateCard(template, today, onClick = { pick { viewModel.create(template) } })
                }
            }
        }
    }
}
