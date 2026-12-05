package com.tiar.journal.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {

    // The first inner SELECT picks the first line of writing as the preview.
    // The second picks the first photo as the cover. A photo block keeps its file path as text.
    @Query(
        """
        SELECT page.*,
            (SELECT block.text FROM block
             WHERE block.pageId = page.id AND block.deletedAt IS NULL AND block.text != ''
                AND block.type != 'Photo'
             ORDER BY block.sortKey LIMIT 1) AS preview,
            (SELECT block.text FROM block
             WHERE block.pageId = page.id AND block.deletedAt IS NULL AND block.type = 'Photo'
             ORDER BY block.sortKey LIMIT 1) AS cover
        FROM page
        WHERE page.notebookId = :notebookId AND page.deletedAt IS NULL
        ORDER BY page.sortKey
        """
    )
    fun observePages(notebookId: String): Flow<List<PageWithPreview>>

    // A page belongs to its pinned date, or else to the local day it was created.
    // Pages in a locked notebook stay out of the calendar, here and in the counts below.
    @Query(
        """
        SELECT page.*,
            (SELECT block.text FROM block
             WHERE block.pageId = page.id AND block.deletedAt IS NULL AND block.text != ''
                AND block.type != 'Photo'
             ORDER BY block.sortKey LIMIT 1) AS preview,
            (SELECT block.text FROM block
             WHERE block.pageId = page.id AND block.deletedAt IS NULL AND block.type = 'Photo'
             ORDER BY block.sortKey LIMIT 1) AS cover
        FROM page
        WHERE page.deletedAt IS NULL
            AND COALESCE(page.date, date(page.createdAt / 1000, 'unixepoch', 'localtime')) = :day
            AND page.notebookId NOT IN (SELECT id FROM notebook WHERE isLocked = 1)
        ORDER BY page.createdAt
        """
    )
    fun observePagesOn(day: String): Flow<List<PageWithPreview>>

    @Query(
        """
        SELECT COALESCE(date, date(createdAt / 1000, 'unixepoch', 'localtime')) AS date, 'Page' AS kind, COUNT(*) AS count
        FROM page
        WHERE deletedAt IS NULL
            AND COALESCE(date, date(createdAt / 1000, 'unixepoch', 'localtime')) BETWEEN :from AND :to
            AND notebookId NOT IN (SELECT id FROM notebook WHERE isLocked = 1)
        GROUP BY 1
        """
    )
    fun observePageCounts(from: String, to: String): Flow<List<DayCount>>

    @Query("SELECT sortKey FROM page WHERE notebookId = :notebookId ORDER BY sortKey LIMIT 1")
    suspend fun firstSortKey(notebookId: String): String?

    @Query("SELECT * FROM page WHERE id = :pageId")
    suspend fun getPage(pageId: String): PageEntity?

    @Query("SELECT * FROM block WHERE pageId = :pageId AND deletedAt IS NULL ORDER BY sortKey")
    suspend fun getBlocks(pageId: String): List<BlockEntity>

    @Insert
    suspend fun insertPage(page: PageEntity)

    @Query("UPDATE page SET title = :title, updatedAt = :now, dirty = 1 WHERE id = :pageId")
    suspend fun updateTitle(pageId: String, title: String, now: Long)

    @Query("UPDATE page SET background = :background, updatedAt = :now, dirty = 1 WHERE id = :pageId")
    suspend fun updateBackground(pageId: String, background: String, now: Long)

    @Query("UPDATE page SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id = :pageId")
    suspend fun deletePage(pageId: String, now: Long)

    // Insert new blocks and replace changed ones in a single call.
    @Upsert
    suspend fun upsertBlocks(blocks: List<BlockEntity>)

    @Query("UPDATE block SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id IN (:ids)")
    suspend fun deleteBlocks(ids: List<String>, now: Long)
}
