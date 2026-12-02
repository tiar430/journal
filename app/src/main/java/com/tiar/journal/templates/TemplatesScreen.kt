package com.tiar.journal.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.Space
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class TemplatesViewModel(catalog: TemplateCatalog) : ViewModel() {
    val templates: StateFlow<List<Template>?> = flow { emit(catalog.all()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

// The Templates tab: search, category chips and every template as a card.
@Composable
fun TemplatesScreen(contentPadding: PaddingValues, onOpen: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel { TemplatesViewModel(app.container.templates) }
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val today = remember { LocalDate.now() }
    val query = rememberTextFieldState()
    // The chosen category by name, so it survives rotation. null means All.
    var categoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val category = TemplateCategory.entries.firstOrNull { it.name == categoryName }

    val all = templates ?: return
    val shown = all.search(query.text.toString(), category)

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
                top = Space.xl,
                bottom = contentPadding.calculateBottomPadding() + Space.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    BasicText("TEMPLATES", style = type.label.copy(color = colors.brass))
                    Spacer(Modifier.height(Space.xs))
                    BasicText("A drawer of stationery", style = type.display.copy(color = colors.ink))
                    Spacer(Modifier.height(Space.xs))
                    BasicText(
                        "${all.size} pages ready to use. Open one to see it full size.",
                        style = type.body.copy(color = colors.inkSoft),
                    )
                    Spacer(Modifier.height(Space.lg))
                    SearchField(query)
                    Spacer(Modifier.height(Space.md))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    ) {
                        Chip("All", selected = category == null, onClick = { categoryName = null })
                        TemplateCategory.entries.forEach { choice ->
                            Chip(choice.short, selected = category == choice, onClick = { categoryName = choice.name })
                        }
                    }
                }
            }

            if (shown.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    BasicText(
                        "No template matches \"${query.text}\". Try one word, such as daily or mood.",
                        style = type.body.copy(color = colors.inkSoft),
                        modifier = Modifier.padding(vertical = Space.xl),
                    )
                }
            }

            items(shown, key = { it.id }) { template ->
                TemplateCard(template, today, onClick = { onOpen(template.id) })
            }
        }
    }
}

@Composable
private fun SearchField(state: TextFieldState) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val shape = RoundedCornerShape(percent = 50)
    BasicTextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.paperRaised)
            .border(1.dp, colors.rule, shape)
            .padding(horizontal = Space.lg, vertical = Space.md)
            .semantics { contentDescription = "Search templates" },
        textStyle = type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.brass),
        lineLimits = TextFieldLineLimits.SingleLine,
        decorator = { field ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                JournalIcon(IconKind.Search, colors.inkSoft, size = 18.dp)
                Spacer(Modifier.width(Space.sm))
                Box {
                    if (state.text.isEmpty()) {
                        BasicText("Search daily, mood, notes", style = type.body.copy(color = colors.inkSoft.copy(alpha = 0.6f)))
                    }
                    field()
                }
            }
        },
    )
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Pressable(onClick = onClick) {
        BasicText(
            text,
            style = JournalTheme.type.label.copy(color = if (selected) colors.onBrass else colors.ink, letterSpacing = JournalTheme.type.caption.letterSpacing),
            modifier = Modifier
                .clip(shape)
                .background(if (selected) colors.brass else colors.paperRaised)
                .border(1.dp, if (selected) colors.brass else colors.rule, shape)
                .padding(horizontal = Space.lg, vertical = Space.sm),
        )
    }
}
