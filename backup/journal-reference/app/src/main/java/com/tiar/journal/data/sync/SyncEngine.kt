package com.tiar.journal.data.sync

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.room.withTransaction
import com.tiar.journal.data.db.AgendaEntity
import com.tiar.journal.data.db.BlockEntity
import com.tiar.journal.data.db.JournalDatabase
import com.tiar.journal.data.db.NotebookEntity
import com.tiar.journal.data.db.PageEntity
import com.tiar.journal.data.db.StickerEntity
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

// What one sync did. agendaIds lists the tasks and events that arrived, so their reminders can follow.
data class SyncResult(val sent: Int, val received: Int, val agendaIds: List<String>)

// How sync reads and writes one table. The engine below runs the same steps for all 5.
private class SyncTable<T>(
    val name: String,
    val serializer: KSerializer<T>,
    val dirty: suspend () -> List<T>,
    val find: suspend (String) -> T?,
    val save: suspend (T) -> Unit,
    val markClean: suspend (String, Long) -> Unit,
    val id: (T) -> String,
    val updatedAt: (T) -> Long,
    val clean: (T) -> T,
)

// Sends the rows you changed, then takes the rows your other phone changed.
// When both phones changed the same row, the later edit wins.
class SyncEngine(private val database: JournalDatabase, private val state: SharedPreferences) {
    private val dao = database.syncDao()
    private val json = Json { ignoreUnknownKeys = true }

    // The order matters only for reading the code: a row never needs its notebook or page to arrive first.
    private val tables = listOf(
        SyncTable(
            name = "notebooks",
            serializer = NotebookEntity.serializer(),
            dirty = dao::dirtyNotebooks,
            find = dao::notebook,
            save = dao::saveNotebook,
            markClean = dao::cleanNotebook,
            id = { it.id },
            updatedAt = { it.updatedAt },
            clean = { it.copy(dirty = false) },
        ),
        SyncTable(
            name = "pages",
            serializer = PageEntity.serializer(),
            dirty = dao::dirtyPages,
            find = dao::page,
            save = dao::savePage,
            markClean = dao::cleanPage,
            id = { it.id },
            updatedAt = { it.updatedAt },
            clean = { it.copy(dirty = false) },
        ),
        SyncTable(
            name = "blocks",
            serializer = BlockEntity.serializer(),
            dirty = dao::dirtyBlocks,
            find = dao::block,
            save = dao::saveBlock,
            markClean = dao::cleanBlock,
            id = { it.id },
            updatedAt = { it.updatedAt },
            clean = { it.copy(dirty = false) },
        ),
        SyncTable(
            name = "stickers",
            serializer = StickerEntity.serializer(),
            dirty = dao::dirtyStickers,
            find = dao::sticker,
            save = dao::saveSticker,
            markClean = dao::cleanSticker,
            id = { it.id },
            updatedAt = { it.updatedAt },
            clean = { it.copy(dirty = false) },
        ),
        SyncTable(
            name = "agenda",
            serializer = AgendaEntity.serializer(),
            dirty = dao::dirtyAgenda,
            find = dao::agendaItem,
            save = dao::saveAgenda,
            markClean = dao::cleanAgenda,
            id = { it.id },
            updatedAt = { it.updatedAt },
            clean = { it.copy(dirty = false) },
        ),
    )

    suspend fun sync(backend: SyncBackend, uid: String): SyncResult {
        if (state.getString(KEY_UID, null) != uid) {
            // First sync for this account: everything goes up once, everything comes down once.
            dao.markAllDirty()
            state.edit {
                clear()
                putString(KEY_UID, uid)
            }
        }
        var sent = 0
        for (table in tables) sent += push(backend, table)
        var received = 0
        val agendaIds = mutableListOf<String>()
        for (table in tables) {
            val ids = pull(backend, table)
            received += ids.size
            if (table.name == AGENDA) agendaIds += ids
        }
        return SyncResult(sent, received, agendaIds)
    }

    private suspend fun <T> push(backend: SyncBackend, table: SyncTable<T>): Int {
        val rows = table.dirty()
        if (rows.isEmpty()) return 0
        backend.push(rows.map { RemoteRow(table.name, table.id(it), json.encodeToString(table.serializer, it), table.updatedAt(it)) })
        // A row edited during the upload has a newer updatedAt, so it stays dirty for the next sync.
        for (row in rows) table.markClean(table.id(row), table.updatedAt(row))
        return rows.size
    }

    private suspend fun <T> pull(backend: SyncBackend, table: SyncTable<T>): List<String> {
        val key = "pulled_${table.name}"
        val rows = backend.pull(table.name, state.getLong(key, 0))
        if (rows.isEmpty()) return emptyList()
        val applied = mutableListOf<String>()
        database.withTransaction {
            for (row in rows) {
                val remote = json.decodeFromString(table.serializer, row.json)
                val local = table.find(row.id)
                // The later edit wins. The same time means it is your own row coming back.
                if (local == null || table.updatedAt(remote) > table.updatedAt(local)) {
                    table.save(table.clean(remote))
                    applied += row.id
                }
            }
        }
        state.edit { putLong(key, rows.maxOf { it.syncedAt }) }
        return applied
    }

    private companion object {
        const val KEY_UID = "uid"
        const val AGENDA = "agenda"
    }
}
