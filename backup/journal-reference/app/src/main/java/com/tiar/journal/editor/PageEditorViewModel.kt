package com.tiar.journal.editor

import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tiar.journal.data.SortKey
import com.tiar.journal.data.repo.Block
import com.tiar.journal.data.repo.BlockType
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.data.repo.Sticker
import com.tiar.journal.data.repo.StickerKind
import com.tiar.journal.data.repo.StickerRepository
import com.tiar.journal.designsystem.PageBackground
import com.tiar.journal.export.PrintPage
import com.tiar.journal.photos.PhotoStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import kotlin.math.abs

// One block while you edit it. Compose watches type, checked, sortKey and text and redraws on change.
class EditorBlock(
    val id: String,
    type: BlockType,
    text: String,
    checked: Boolean,
    sortKey: String,
    marks: String = "",
    cursorAtStart: Boolean = false,
) {
    var type by mutableStateOf(type)
    var checked by mutableStateOf(checked)
    var sortKey by mutableStateOf(sortKey)
    val text = TextFieldState(text, if (cursorAtStart) TextRange(0) else TextRange(text.length)).apply {
        applyMarks(marks)
    }

    fun toBlock() = Block(id, type, text.text.toString(), checked, sortKey, text.marksToString())
}

// One sticker while you edit the page. Compose redraws it when x, y, size or rotation change.
class EditorSticker(
    val id: String,
    val kind: StickerKind,
    x: Float,
    y: Float,
    size: Float,
    rotation: Float,
    val createdAt: Long,
) {
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var size by mutableFloatStateOf(size)
    var rotation by mutableFloatStateOf(rotation)

    fun toSticker() = Sticker(id, kind, x, y, size, rotation, createdAt)
}

class PageEditorViewModel(
    private val pageId: String,
    private val repository: PageRepository,
    private val photos: PhotoStore,
    private val stickerRepository: StickerRepository,
) : ViewModel() {

    val title = TextFieldState()
    val blocks = mutableStateListOf<EditorBlock>()
    val stickers = mutableStateListOf<EditorSticker>()

    var loaded by mutableStateOf(false)
        private set
    var createdAt by mutableLongStateOf(0L)
        private set
    var background by mutableStateOf(PageBackground.Plain)
        private set

    // The block that should take the cursor next. The screen moves focus, then clears it.
    var focusRequest by mutableStateOf<String?>(null)

    // The block that has the cursor now. The toolbar acts on it.
    var focusedId by mutableStateOf<String?>(null)

    // The sticker your gestures move. Null means you are writing.
    var selectedSticker by mutableStateOf<String?>(null)
        private set

    private var savedTitle = ""
    private var savedBlocks = mapOf<String, Block>()
    private var savedStickers = mapOf<String, Sticker>()

    // Autosave and save-now can both run. The lock lets only one write at a time.
    private val saveLock = Mutex()

    init {
        viewModelScope.launch {
            val page = repository.loadPage(pageId) ?: return@launch
            title.edit { replace(0, length, page.title) }
            savedTitle = page.title
            createdAt = page.createdAt
            background = PageBackground.entries.firstOrNull { it.name == page.background } ?: PageBackground.Plain
            blocks.addAll(page.blocks.map { EditorBlock(it.id, it.type, it.text, it.checked, it.sortKey, it.marks) })
            savedBlocks = page.blocks.associateBy { it.id }
            val placed = stickerRepository.load(pageId)
            stickers.addAll(placed.map { EditorSticker(it.id, it.kind, it.x, it.y, it.size, it.rotation, it.createdAt) })
            savedStickers = placed.associateBy { it.id }
            loaded = true
            autosave()
        }
    }

    // Watches the title, every block and every sticker. 600 ms after the last change, writes only what changed.
    private suspend fun autosave() {
        snapshotFlow { Triple(title.text.toString(), blocks.map { it.toBlock() }, stickers.map { it.toSticker() }) }
            .collectLatest { (newTitle, current, placed) ->
                delay(600)
                save(newTitle, current, placed)
            }
    }

    private suspend fun save(newTitle: String, current: List<Block>, placed: List<Sticker>) {
        saveLock.withLock {
            if (newTitle != savedTitle) {
                repository.saveTitle(pageId, newTitle)
                savedTitle = newTitle
            }
            val changed = current.filter { savedBlocks[it.id] != it }
            val removed = savedBlocks.keys - current.map { it.id }.toSet()
            repository.saveBlocks(pageId, changed)
            repository.deleteBlocks(removed.toList())
            savedBlocks = current.associateBy { it.id }

            val moved = placed.filter { savedStickers[it.id] != it }
            val peeled = savedStickers.keys - placed.map { it.id }.toSet()
            stickerRepository.save(pageId, moved)
            stickerRepository.delete(peeled.toList())
            savedStickers = placed.associateBy { it.id }
        }
    }

    // Writes right away, without the 600 ms wait. NonCancellable lets it finish even
    // when Android closes the screen while it runs.
    fun saveNow() {
        if (!loaded) return
        val newTitle = title.text.toString()
        val current = blocks.map { it.toBlock() }
        val placed = stickers.map { it.toSticker() }
        viewModelScope.launch(NonCancellable) {
            save(newTitle, current, placed)
        }
    }

    // Adds a block after afterId, or at the end when afterId is null, and moves the cursor into it.
    fun insertAfter(afterId: String?, type: BlockType, text: String = ""): String {
        val index = blocks.indexOfFirst { it.id == afterId }
        val at = if (index == -1) blocks.size else index + 1
        val key = SortKey.between(blocks.getOrNull(at - 1)?.sortKey, blocks.getOrNull(at)?.sortKey)
        val block = EditorBlock(UUID.randomUUID().toString(), type, text, false, key, cursorAtStart = true)
        blocks.add(at, block)
        focusRequest = block.id
        return block.id
    }

    // Enter on a heading, checklist item or bullet. head and tail are the text before and after the cursor.
    fun onEnter(blockId: String, head: String, tail: String) {
        val block = blocks.firstOrNull { it.id == blockId } ?: return
        val isList = block.type == BlockType.Check || block.type == BlockType.Bullet
        if (isList && head.isEmpty() && tail.isEmpty()) {
            // Enter on an empty list item ends the list, like in most editors.
            block.type = BlockType.Text
            return
        }
        val next = if (block.type == BlockType.Heading) BlockType.Text else block.type
        insertAfter(blockId, next, tail)
    }

    // Enter in the title moves into the page instead of adding a line to the title.
    fun onTitleEnter(tail: String) {
        val first = blocks.firstOrNull()
        if (tail.isEmpty() && first != null && first.type.hasText) {
            focusRequest = first.id
            return
        }
        val key = SortKey.between(null, first?.sortKey)
        val block = EditorBlock(UUID.randomUUID().toString(), BlockType.Text, tail, false, key, cursorAtStart = true)
        blocks.add(0, block)
        focusRequest = block.id
    }

    fun changeType(type: BlockType) {
        val block = blocks.firstOrNull { it.id == focusedId } ?: return
        if (block.type.hasText) block.type = type
    }

    // Bold, italic, underline or highlight on the focused block.
    fun toggleMark(mark: Mark) {
        val block = blocks.firstOrNull { it.id == focusedId } ?: return
        if (block.type.hasText) block.text.toggleMark(mark)
    }

    fun toggle(blockId: String) {
        val block = blocks.firstOrNull { it.id == blockId } ?: return
        block.checked = !block.checked
    }

    // Moves a block to a new position. Only its sortKey changes, so one row is written.
    fun move(blockId: String, toIndex: Int) {
        val from = blocks.indexOfFirst { it.id == blockId }
        if (from == -1) return
        val block = blocks.removeAt(from)
        val at = toIndex.coerceIn(0, blocks.size)
        if (at != from) {
            block.sortKey = SortKey.between(blocks.getOrNull(at - 1)?.sortKey, blocks.getOrNull(at)?.sortKey)
        }
        blocks.add(at, block)
    }

    fun addText() {
        insertAfter(focusedId ?: blocks.lastOrNull()?.id, BlockType.Text)
    }

    fun addDivider() {
        val divider = insertAfter(focusedId ?: blocks.lastOrNull()?.id, BlockType.Divider)
        insertAfter(divider, BlockType.Text)
    }

    // Copies the picked photo into the app first. The block appears once the copy is saved.
    fun addPhoto(uri: Uri) {
        val after = focusedId ?: blocks.lastOrNull()?.id
        viewModelScope.launch {
            val path = photos.import(uri) ?: return@launch
            val photo = insertAfter(after, BlockType.Photo, path)
            insertAfter(photo, BlockType.Text)
        }
    }

    fun deleteFocused() {
        val index = blocks.indexOfFirst { it.id == focusedId }
        if (index == -1) return
        blocks.removeAt(index)
        focusedId = null
        if (blocks.isEmpty()) {
            insertAfter(null, BlockType.Text)
        } else {
            focusRequest = blocks[maxOf(0, index - 1)].id
        }
    }

    // A tap on the empty paper below the last block.
    fun continueWriting() {
        val last = blocks.lastOrNull()
        if (last != null && last.type == BlockType.Text && last.text.text.isEmpty()) {
            focusRequest = last.id
        } else {
            insertAfter(null, BlockType.Text)
        }
    }

    // A new sticker lands in the middle of the page at height y, a quarter of the page wide, selected.
    fun addSticker(kind: StickerKind, y: Float) {
        val sticker = EditorSticker(UUID.randomUUID().toString(), kind, 0.5f, y, 0.25f, 0f, System.currentTimeMillis())
        stickers.add(sticker)
        selectSticker(sticker.id)
    }

    // Selecting a sticker also clears focusedId, so the toolbar stops acting on the last block.
    fun selectSticker(id: String?) {
        selectedSticker = id
        if (id != null) focusedId = null
    }

    // pan is in page widths, zoom is a factor and turn is in degrees. maxY is the bottom of the page.
    fun transformSticker(panX: Float, panY: Float, zoom: Float, turn: Float, maxY: Float) {
        val sticker = stickers.firstOrNull { it.id == selectedSticker } ?: return
        sticker.x = (sticker.x + panX).coerceIn(0f, 1f)
        sticker.y = (sticker.y + panY).coerceIn(0f, maxY)
        sticker.size = (sticker.size * zoom).coerceIn(0.1f, 0.8f)
        sticker.rotation = (sticker.rotation + turn) % 360f
    }

    // A tap while a sticker is selected. On a sticker it selects that one, on empty paper it finishes.
    // The last sticker in the list is drawn on top, so the search starts there.
    fun tapStickers(x: Float, y: Float) {
        selectSticker(stickers.lastOrNull { abs(x - it.x) <= it.size / 2 && abs(y - it.y) <= it.size / 2 }?.id)
    }

    fun deleteSticker() {
        stickers.removeAll { it.id == selectedSticker }
        selectSticker(null)
    }

    // A copy of the page as it is on screen now, for an export.
    fun printPage() = PrintPage(title.text.toString(), background, blocks.map { it.toBlock() }, stickers.map { it.toSticker() })

    // The page background is saved at once, it is a single tap.
    fun changeBackground(choice: PageBackground) {
        background = choice
        viewModelScope.launch {
            repository.saveBackground(pageId, choice.name)
        }
    }

    suspend fun deletePage() {
        repository.deletePage(pageId)
    }
}
