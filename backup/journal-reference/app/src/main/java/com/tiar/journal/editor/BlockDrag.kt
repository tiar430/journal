package com.tiar.journal.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Tracks one drag of a block: which block, how far it moved, and where it would land.
class BlockDrag {
    var draggingId by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    // Top and height of every block in pixels, measured inside the page.
    private val bounds = mutableMapOf<String, Pair<Float, Int>>()

    fun place(id: String, top: Float, height: Int) {
        bounds[id] = top to height
    }

    fun start(id: String) {
        draggingId = id
        offset = 0f
    }

    fun dragBy(dy: Float) {
        offset += dy
    }

    fun cancel() {
        draggingId = null
        offset = 0f
    }

    // The position the dragged block would take, counted in the list without it.
    fun target(order: List<String>): Int? {
        val id = draggingId ?: return null
        val (top, height) = bounds[id] ?: return null
        val center = top + offset + height / 2f
        val others = order.filter { it != id }
        val index = others.indexOfFirst { other ->
            val (otherTop, otherHeight) = bounds[other] ?: return@indexOfFirst false
            center < otherTop + otherHeight / 2f
        }
        return if (index == -1) others.size else index
    }

    fun finish(order: List<String>, onMove: (String, Int) -> Unit) {
        val id = draggingId
        val to = target(order)
        cancel()
        if (id != null && to != null) onMove(id, to)
    }
}
