package com.tiar.journal.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

// Everything sync reads and writes, for the 5 tables that travel between phones.
// dirty = 1 marks a row changed on this phone and not yet sent.
@Dao
interface SyncDao {
    @Query("SELECT * FROM notebook WHERE dirty = 1")
    suspend fun dirtyNotebooks(): List<NotebookEntity>

    @Query("SELECT * FROM page WHERE dirty = 1")
    suspend fun dirtyPages(): List<PageEntity>

    @Query("SELECT * FROM block WHERE dirty = 1")
    suspend fun dirtyBlocks(): List<BlockEntity>

    @Query("SELECT * FROM sticker WHERE dirty = 1")
    suspend fun dirtyStickers(): List<StickerEntity>

    @Query("SELECT * FROM agenda_item WHERE dirty = 1")
    suspend fun dirtyAgenda(): List<AgendaEntity>

    // Clean only if the row was not edited again while it was being sent.
    @Query("UPDATE notebook SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun cleanNotebook(id: String, updatedAt: Long)

    @Query("UPDATE page SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun cleanPage(id: String, updatedAt: Long)

    @Query("UPDATE block SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun cleanBlock(id: String, updatedAt: Long)

    @Query("UPDATE sticker SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun cleanSticker(id: String, updatedAt: Long)

    @Query("UPDATE agenda_item SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun cleanAgenda(id: String, updatedAt: Long)

    @Query("SELECT * FROM notebook WHERE id = :id")
    suspend fun notebook(id: String): NotebookEntity?

    @Query("SELECT * FROM page WHERE id = :id")
    suspend fun page(id: String): PageEntity?

    @Query("SELECT * FROM block WHERE id = :id")
    suspend fun block(id: String): BlockEntity?

    @Query("SELECT * FROM sticker WHERE id = :id")
    suspend fun sticker(id: String): StickerEntity?

    @Query("SELECT * FROM agenda_item WHERE id = :id")
    suspend fun agendaItem(id: String): AgendaEntity?

    @Upsert
    suspend fun saveNotebook(row: NotebookEntity)

    @Upsert
    suspend fun savePage(row: PageEntity)

    @Upsert
    suspend fun saveBlock(row: BlockEntity)

    @Upsert
    suspend fun saveSticker(row: StickerEntity)

    @Upsert
    suspend fun saveAgenda(row: AgendaEntity)

    @Query("UPDATE notebook SET dirty = 1")
    suspend fun markNotebooksDirty()

    @Query("UPDATE page SET dirty = 1")
    suspend fun markPagesDirty()

    @Query("UPDATE block SET dirty = 1")
    suspend fun markBlocksDirty()

    @Query("UPDATE sticker SET dirty = 1")
    suspend fun markStickersDirty()

    @Query("UPDATE agenda_item SET dirty = 1")
    suspend fun markAgendaDirty()

    // A new account has nothing on the server yet, so every row goes up once.
    @Transaction
    suspend fun markAllDirty() {
        markNotebooksDirty()
        markPagesDirty()
        markBlocksDirty()
        markStickersDirty()
        markAgendaDirty()
    }
}
