package com.tiar.journal.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface StickerDao {
    // Oldest first, so newer stickers draw on top.
    @Query("SELECT * FROM sticker WHERE pageId = :pageId AND deletedAt IS NULL ORDER BY createdAt")
    suspend fun forPage(pageId: String): List<StickerEntity>

    @Upsert
    suspend fun upsert(stickers: List<StickerEntity>)

    @Query("UPDATE sticker SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id IN (:ids)")
    suspend fun delete(ids: List<String>, now: Long)
}
