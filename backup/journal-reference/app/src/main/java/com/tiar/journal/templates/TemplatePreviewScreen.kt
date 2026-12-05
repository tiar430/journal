package com.tiar.journal.templates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.data.repo.NotebookRepository
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.designsystem.BrassOrnament
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.Space
import com.tiar.journal.designsystem.pagePattern
import com.tiar.journal.designsystem.pageTint
import com.tiar.journal.notebooks.coverColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TemplatePreviewViewModel(
    templateId: String,
    catalog: TemplateCatalog,
    notebooks: NotebookRepository,
    private val pages: PageRepository,
) : ViewModel() {

    val template: StateFlow<Template?> = flow { emit(catalog.all().firstOrNull { it.id == templateId }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val notebooks: StateFlow<List<Notebook>?> = notebooks.observeNotebooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun create(notebookId: String, template: Template): String = pages.createFromTemplate(notebookId, template)
}

// One template at full size, then a choice of notebook to put the new page in.
@Composable
fun TemplatePreviewScreen(
    templateId: String,
    contentPadding: PaddingValues,
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel(key = "preview-$templateId") {
        TemplatePreviewViewModel(templateId, app.container.templates, app.container.notebooks, app.container.pages)
    }
    val template by viewModel.template.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val today = remember { LocalDate.now() }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val shown = template ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.xl)
                .padding(bottom = contentPadding.calculateBottomPadding() + Space.xxl),
        ) {
            Spacer(Modifier.height(Space.sm))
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
            BasicText(shown.category.label.uppercase(), style = type.label.copy(color = colors.brass))
            Spacer(Modifier.height(Space.xs))
            BasicText(shown.title, style = type.display.copy(color = colors.ink))
            Spacer(Modifier.height(Space.xs))
            BasicText(shown.description, style = type.body.copy(color = colors.inkSoft))
            if (shown.tags.isNotEmpty()) {
                Spacer(Modifier.height(Space.sm))
                BasicText(shown.tags.joinToString("  ·  "), style = type.caption.copy(color = colors.inkSoft))
            }
            Spacer(Modifier.height(Space.lg))

            PillButton(
                text = if (choosing) "Choose a notebook" else "Use this template",
                onClick = { choosing = !choosing },
                modifier = Modifier.fillMaxWidth(),
                filled = !choosing,
            )
            AnimatedVisibility(visible = choosing) {
                Column(
                    modifier = Modifier.padding(top = Space.md),
                    verticalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    val list = notebooks.orEmpty()
                    if (list.isEmpty()) {
                        BasicText(
                            "Make a notebook in the Notebooks tab first, then come back here.",
                            style = type.body.copy(color = colors.inkSoft),
                        )
                    }
                    list.forEach { notebook ->
                        NotebookRow(notebook) {
                            if (!busy) {
                                busy = true
                                scope.launch { onCreated(viewModel.create(notebook.id, shown)) }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.xl))
            FullPage(shown, today)
        }
    }
}

// The notebook to add the page to: a small swatch of its cover and its name.
@Composable
private fun NotebookRow(notebook: Notebook, onClick: () -> Unit) {
    val colors = JournalTheme.colors
    val cover = coverColors(notebook.cover)
    val shape = RoundedCornerShape(16.dp)
    Pressable(onClick = onClick, modifier = Modifier.semantics { contentDescription = "Add to ${notebook.title}" }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.paperRaised)
                .border(1.dp, colors.rule, shape)
                .padding(horizontal = Space.lg, vertical = Space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 22.dp, height = 30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(cover.fill),
            )
            Spacer(Modifier.width(Space.md))
            BasicText(notebook.title, style = JournalTheme.type.title.copy(color = colors.ink))
        }
    }
}

// The whole template drawn on its paper at full size, with today's date filled in.
@Composable
private fun FullPage(template: Template, today: LocalDate) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 10.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(shape)
            .background(colors.paper)
            .pageTint(template.background, colors)
            .pagePattern(template.background, colors)
            .padding(Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        BasicText(
            Placeholders.fill(template.pageTitle, today, template.prompts).ifBlank { template.title },
            style = type.headline.copy(color = colors.ink),
        )
        Spacer(Modifier.height(Space.sm))
        template.blocks.forEach { spec ->
            val text = Placeholders.fill(spec.text.orEmpty(), today, template.prompts)
            when (spec) {
                is BlockSpec.Heading -> BasicText(
                    text,
                    style = type.title.copy(color = colors.ink),
                    modifier = Modifier.padding(top = Space.sm),
                )
                BlockSpec.Divider -> BrassOrnament(Modifier.fillMaxWidth().padding(vertical = Space.sm))
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    when (spec) {
                        is BlockSpec.Check -> Box(Modifier.size(18.dp).border(1.5.dp, colors.inkSoft, CircleShape))
                        is BlockSpec.Bullet -> Box(Modifier.size(6.dp).clip(CircleShape).background(colors.brass))
                        else -> Unit
                    }
                    if (spec !is BlockSpec.Text) Spacer(Modifier.width(Space.md))
                    if (text.isBlank()) {
                        Box(Modifier.fillMaxWidth(0.6f).height(1.dp).background(colors.inkSoft.copy(alpha = 0.25f)))
                    } else {
                        BasicText(text, style = type.body.copy(color = colors.inkSoft))
                    }
                }
            }
        }
    }
}
