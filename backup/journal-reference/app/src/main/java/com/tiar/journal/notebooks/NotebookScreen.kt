package com.tiar.journal.notebooks

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.data.repo.NotebookRepository
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.data.repo.PageSummary
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.Space
import com.tiar.journal.photos.PhotoImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class NotebookViewModel(
    private val notebookId: String,
    private val notebooks: NotebookRepository,
    pages: PageRepository,
) : ViewModel() {

    val notebook: StateFlow<Notebook?> = notebooks.observeNotebook(notebookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val pageList: StateFlow<List<PageSummary>?> = pages.observePages(notebookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setLocked(locked: Boolean) {
        viewModelScope.launch { notebooks.setLocked(notebookId, locked) }
    }
}

// One notebook opened: its cover color, its name and its pages, newest first.
@Composable
fun NotebookScreen(
    notebookId: String,
    contentPadding: PaddingValues,
    onOpenPage: (String) -> Unit,
    onNewPage: () -> Unit,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as JournalApp
    val viewModel = viewModel(key = "notebook-$notebookId") {
        NotebookViewModel(notebookId, app.container.notebooks, app.container.pages)
    }
    val notebook by viewModel.notebook.collectAsStateWithLifecycle()
    val pages by viewModel.pageList.collectAsStateWithLifecycle()
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }

    val book = notebook ?: return
    val list = pages ?: return

    // Turning the lock on or off asks for your fingerprint or screen lock first.
    val toggleLock: () -> Unit = toggle@{
        val lock = app.container.lock
        if (!lock.available()) {
            notice = "Set a screen lock in Android Settings first, then lock this notebook."
            return@toggle
        }
        if (activity == null) return@toggle
        val lockNow = !book.locked
        scope.launch {
            if (lock.confirm(activity, book.id, if (lockNow) "Lock ${book.title}" else "Remove the lock")) {
                viewModel.setLocked(lockNow)
                notice = if (lockNow) "Locked. After a minute away it asks for your fingerprint again." else null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.sm,
                bottom = contentPadding.calculateBottomPadding() + Space.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            item(key = "header") {
                Column {
                    Row(Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(interactionSource = null, indication = null, onClick = onBack)
                                .semantics { contentDescription = "Back" },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            JournalIcon(IconKind.Back, colors.ink, size = 22.dp)
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(interactionSource = null, indication = null, onClick = toggleLock)
                                .semantics { contentDescription = if (book.locked) "Remove lock" else "Lock notebook" },
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            JournalIcon(
                                if (book.locked) IconKind.Lock else IconKind.Unlock,
                                if (book.locked) colors.brass else colors.ink,
                                size = 22.dp,
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.md))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(width = 6.dp, height = 44.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(coverColors(book.cover).fill),
                        )
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            BasicText(book.title, style = type.display.copy(color = colors.ink), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            BasicText(
                                text = if (list.size == 1) "1 page" else "${list.size} pages",
                                style = type.body.copy(color = colors.inkSoft),
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.xl))
                    PillButton(
                        text = "New page",
                        onClick = onNewPage,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    notice?.let {
                        Spacer(Modifier.height(Space.sm))
                        BasicText(it, style = type.caption.copy(color = colors.inkSoft))
                    }
                    Spacer(Modifier.height(Space.md))
                }
            }

            items(list, key = { it.id }) { page ->
                PageCard(page, onClick = { onOpenPage(page.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun PageCard(page: PageSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val shape = RoundedCornerShape(20.dp)
    val date = Instant.ofEpochMilli(page.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()

    Pressable(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(colors.paperRaised)
                .padding(Space.xl),
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(
                    text = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())).uppercase(),
                    style = type.label.copy(color = colors.inkSoft),
                )
                Spacer(Modifier.height(Space.sm))
                BasicText(
                    text = page.title.ifBlank { "Untitled page" },
                    style = type.title.copy(color = if (page.title.isBlank()) colors.inkSoft else colors.ink),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!page.preview.isNullOrBlank()) {
                    Spacer(Modifier.height(Space.xs))
                    BasicText(
                        text = page.preview,
                        style = type.body.copy(color = colors.inkSoft),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // The first photo on the page, cropped to a square.
            if (page.cover != null) {
                Spacer(Modifier.width(Space.md))
                PhotoImage(
                    path = page.cover,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}
