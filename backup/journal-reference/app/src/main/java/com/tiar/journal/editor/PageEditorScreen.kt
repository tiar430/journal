package com.tiar.journal.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tiar.journal.JournalApp
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PageBackground
import com.tiar.journal.designsystem.Space
import com.tiar.journal.designsystem.pagePattern
import com.tiar.journal.designsystem.pageTint
import com.tiar.journal.export.ShareRow
import com.tiar.journal.stickers.StickerLayer
import com.tiar.journal.stickers.StickerTray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PageEditorScreen(pageId: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as JournalApp
    // key = pageId gives every page its own ViewModel.
    val viewModel = viewModel(key = "page-$pageId") { PageEditorViewModel(pageId, app.container.pages, app.container.photos, app.container.stickers) }
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val scope = rememberCoroutineScope()
    val titleEnter = remember { EnterToSplit { _, tail -> scope.launch { viewModel.onTitleEnter(tail) } } }
    val drag = remember { BlockDrag() }
    // Which row of choices shows under the top bar.
    var panel by rememberSaveable { mutableStateOf(TopPanel.None) }
    val scroll = rememberScrollState()
    var pageWidth by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val density = LocalDensity.current
    var sharing by remember { mutableStateOf(false) }

    // The system photo picker. It needs no permission: the app can read only the photo you pick.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.addPhoto(uri)
    }

    // Save at once when you leave the page or the app goes to the background.
    DisposableEffect(Unit) {
        onDispose { viewModel.saveNow() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveNow()
    }

    // safeDrawing includes the keyboard, so the whole editor shrinks above it.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .pageTint(viewModel.background, colors)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = Space.md, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopButton("Back", onClick = onBack) {
                JournalIcon(IconKind.Back, colors.ink, size = 22.dp)
            }
            Spacer(Modifier.weight(1f))
            if (viewModel.loaded) {
                val date = Instant.ofEpochMilli(viewModel.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                // A short date leaves room for 5 buttons. A narrow screen cuts it with ... instead of the buttons.
                BasicText(
                    text = date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                    style = type.caption.copy(color = colors.inkSoft),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            TopButton("Paper", onClick = { panel = panel.toggle(TopPanel.Paper) }) {
                JournalIcon(IconKind.Paper, if (panel == TopPanel.Paper) colors.brass else colors.ink, size = 20.dp)
            }
            TopButton("Stickers", onClick = { panel = panel.toggle(TopPanel.Stickers) }) {
                JournalIcon(IconKind.Sticker, if (panel == TopPanel.Stickers) colors.brass else colors.ink, size = 20.dp)
            }
            TopButton("Share", onClick = { panel = panel.toggle(TopPanel.Share) }) {
                JournalIcon(IconKind.Share, if (panel == TopPanel.Share) colors.brass else colors.ink, size = 20.dp)
            }
            DeleteButton(onDelete = {
                scope.launch {
                    viewModel.deletePage()
                    onBack()
                }
            })
        }

        AnimatedVisibility(
            visible = panel == TopPanel.Paper,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            PaperPicker(
                selected = viewModel.background,
                onPick = viewModel::changeBackground,
            )
        }

        AnimatedVisibility(
            visible = panel == TopPanel.Stickers,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            StickerTray(onPick = { kind ->
                panel = TopPanel.None
                focus.clearFocus()
                // 40 % down the part of the page you can see, in page widths.
                val middle = scroll.value + scroll.viewportSize * 0.4f
                viewModel.addSticker(kind, if (pageWidth > 0) middle / pageWidth else 0.5f)
            })
        }

        AnimatedVisibility(
            visible = panel == TopPanel.Share,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            ShareRow(busy = sharing, onPick = { format ->
                scope.launch {
                    sharing = true
                    try {
                        // The page width in dp, so the export wraps lines where you see them wrap.
                        val widthDp = pageWidth / density.density
                        val file = app.container.exporter.export(viewModel.printPage(), format, widthDp, density.fontScale)
                        panel = TopPanel.None
                        context.startActivity(app.container.exporter.shareIntent(file, format))
                    } finally {
                        sharing = false
                    }
                }
            })
        }

        if (!viewModel.loaded) return@Column

        val order = viewModel.blocks.map { it.id }
        val target = drag.target(order)
        val others = order.filter { it != drag.draggingId }
        // The brass line shows where the dragged block will land.
        val lineAbove = target?.let { others.getOrNull(it) }
        val lineBelow = if (target != null && target == others.size) others.lastOrNull() else null

        // The page scrolls as one piece: the writing, with the sticker layer on top of it.
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .pagePattern(viewModel.background, colors)
                .onSizeChanged { pageWidth = it.width },
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xl)) {
                Spacer(Modifier.height(Space.md))
                BasicTextField(
                    state = viewModel.title,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = type.display.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.brass),
                    inputTransformation = titleEnter,
                    decorator = { field ->
                        Box {
                            if (viewModel.title.text.isEmpty()) {
                                BasicText("Untitled page", style = type.display.copy(color = colors.inkSoft.copy(alpha = 0.45f)))
                            }
                            field()
                        }
                    },
                )
                Spacer(Modifier.height(Space.lg))

                viewModel.blocks.forEach { block ->
                    key(block.id) {
                        val dragging = drag.draggingId == block.id
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { drag.place(block.id, it.positionInParent().y, it.size.height) }
                                .zIndex(if (dragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (dragging) drag.offset else 0f
                                    scaleX = if (dragging) 1.02f else 1f
                                    scaleY = if (dragging) 1.02f else 1f
                                    alpha = if (dragging) 0.92f else 1f
                                }
                                .drawBehind {
                                    val stroke = 2.dp.toPx()
                                    if (block.id == lineAbove) {
                                        drawLine(colors.brass, Offset(0f, 0f), Offset(size.width, 0f), stroke)
                                    }
                                    if (block.id == lineBelow) {
                                        drawLine(colors.brass, Offset(0f, size.height), Offset(size.width, size.height), stroke)
                                    }
                                },
                        ) {
                            BlockRow(block, viewModel, drag)
                        }
                    }
                }

                // Empty paper below the last block. Tapping it continues the page.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clickable(interactionSource = null, indication = null, onClick = viewModel::continueWriting),
                )
            }
            StickerLayer(viewModel, Modifier.matchParentSize())
        }

        EditorToolbar(
            viewModel = viewModel,
            onAddPhoto = {
                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.padding(Space.md),
        )
    }
}

@Composable
private fun TopButton(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

// The rows that can open under the top bar. Opening one closes the others.
private enum class TopPanel {
    None, Paper, Stickers, Share;

    // A second tap on the same button closes its row.
    fun toggle(other: TopPanel) = if (this == other) None else other
}

// The first tap asks, the second tap deletes. After 3 seconds it stops asking.
@Composable
private fun DeleteButton(onDelete: () -> Unit) {
    val colors = JournalTheme.colors
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(asking) {
        if (asking) {
            delay(3000)
            asking = false
        }
    }
    if (asking) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.rose.copy(alpha = 0.18f))
                .clickable(interactionSource = null, indication = null, onClick = onDelete)
                .padding(horizontal = Space.md, vertical = Space.sm)
                .semantics { contentDescription = "Confirm delete page" },
        ) {
            BasicText("Delete page?", style = JournalTheme.type.label.copy(color = colors.ink))
        }
    } else {
        TopButton("Delete page", onClick = { asking = true }) {
            JournalIcon(IconKind.Trash, colors.inkSoft, size = 20.dp)
        }
    }
}

// 6 small paper samples. The chosen one gets a brass border.
@Composable
private fun PaperPicker(selected: PageBackground, onPick: (PageBackground) -> Unit) {
    val colors = JournalTheme.colors
    Row(
        modifier = Modifier.padding(bottom = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        PageBackground.entries.forEach { choice ->
            val shape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 52.dp)
                    .clip(shape)
                    .background(colors.paperRaised)
                    .pageTint(choice, colors)
                    .pagePattern(choice, colors, step = 8.dp)
                    .border(if (choice == selected) 1.5.dp else 1.dp, if (choice == selected) colors.brass else colors.rule, shape)
                    .clickable(interactionSource = null, indication = null) { onPick(choice) }
                    .semantics { contentDescription = "${choice.name} paper" },
            )
        }
    }
}
