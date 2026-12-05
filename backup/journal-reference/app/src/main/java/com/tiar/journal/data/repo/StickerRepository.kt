package com.tiar.journal.data.repo

import com.tiar.journal.data.db.StickerDao
import com.tiar.journal.data.db.StickerEntity

enum class StickerKind { Heart, Star, Sun, Flower, Leaf, Moon, Sparkle, Check }

// x and y place the centre, size is the width. All 3 are fractions of the page width.
data class Sticker(
    val id: String,
    val kind: StickerKind,
    val x: Float,
    val y: Float,
    val size: Float,
    val rotation: Float,
    val createdAt: Long,
)

class StickerRepository(private val dao: StickerDao) {

    // A kind this version does not know is skipped instead of crashing the page.
    suspend fun load(pageId: String): List<Sticker> =
        dao.forPage(pageId).mapNotNull { row ->
            val kind = StickerKind.entries.firstOrNull { it.name == row.kind } ?: return@mapNotNull null
            Sticker(row.id, kind, row.x, row.y, row.size, row.rotation, row.createdAt)
        }

    suspend fun save(pageId: String, stickers: List<Sticker>) {
        if (stickers.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsert(
            stickers.map {
                StickerEntity(
                    id = it.id,
                    pageId = pageId,
                    kind = it.kind.name,
                    x = it.x,
                    y = it.y,
                    size = it.size,
                    rotation = it.rotation,
                    createdAt = it.createdAt,
                    updatedAt = now,
                )
            },
        )
    }

    suspend fun delete(ids: List<String>) {
        if (ids.isEmpty()) return
        dao.delete(ids, System.currentTimeMillis())
    }
}
