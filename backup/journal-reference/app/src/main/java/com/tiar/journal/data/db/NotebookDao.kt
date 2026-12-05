package com.tiar.journal.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Every SQL statement the app runs against the notebook table.
@Dao
interface NotebookDao {

    // A Flow emits a fresh list every time the table changes.
    @Query("SELECT * FROM notebook WHERE deletedAt IS NULL ORDER BY sortKey")
    fun observeAll(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebook WHERE id = :id")
    fun observeById(id: String): Flow<NotebookEntity?>

    // The notebook a page belongs to, so the lock can be checked before the page opens.
    @Query("SELECT notebook.* FROM notebook JOIN page ON page.notebookId = notebook.id WHERE page.id = :pageId")
    fun observeForPage(pageId: String): Flow<NotebookEntity?>

    @Query("UPDATE notebook SET isLocked = :locked, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun setLocked(id: String, locked: Boolean, now: Long)

    @Query("SELECT sortKey FROM notebook ORDER BY sortKey DESC LIMIT 1")
    suspend fun lastSortKey(): String?

    @Insert
    suspend fun insert(notebook: NotebookEntity)
}
