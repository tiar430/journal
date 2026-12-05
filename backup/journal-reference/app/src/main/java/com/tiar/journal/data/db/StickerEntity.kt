package com.tiar.journal.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// One sticker on a page. x, y and size are fractions of the page width, rotation is in degrees.
@Serializable
@Entity(tableName = "sticker", indices = [Index("pageId")])
data class StickerEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    // Heart, Star, Sun and so on: the name of a StickerKind
    val kind: String,
    // The centre of the sticker. x = 0.5 is the middle of the page.
    val x: Float,
    val y: Float,
    // The width of the sticker. 0.25 is a quarter of the page width.
    val size: Float,
    val rotation: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
)
