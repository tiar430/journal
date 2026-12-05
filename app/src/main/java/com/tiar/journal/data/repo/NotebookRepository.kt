package com.tiar.journal.data.repo

import com.tiar.journal.data.SortKey
import com.tiar.journal.data.db.NotebookDao
import com.tiar.journal.data.db.NotebookEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

enum class CoverStyle { Ink, Sage, Rose, Brass, Linen }

// What screens see. No Room annotations, no sync column.
data class Notebook(
	val id: String,
	val title: String,
	val cover: CoverStyle,
	val createdAt: Long,
	val locked: Boolean,
)

// The only class that talks to NotebookDao. Screens and ViewModels go through here.
class NotebookRepository(private val dao: NotebookDao) {
	fun observeNotebooks(): Flow<List<Notebook>> =
		dao.observeAll().map { rows -> rows.map { it.toNotebook() } }
	fun observeNotebook(id: String): Flow<Notebook?> =
		dao.observeById(id).map { it?.toNotebook() }

	fun observeNotebookOfPage(pageId: String): Flow<Notebook?> =
		dao.observeForPage(pageId).map { it?.toNotebook() }
	suspend fun setLocked(id: String, locked: Boolean) {
		dao.setLocked(id, locked, System.currentTimeMillis())
	}
		
	suspend fun createNotebook(title: String, cover: CoverStyle): String {
		val now = System.currentTimeMillis()
		val id = UUID.randomUUID().toString()
		dao.insert(
			NotebookEntity(
				id = id,
				title = title.trim(),
				coverStyle = cover.name,
				sortKey = SortKey.between(dao.lastSortKey(), null),
				createdAt = now,
				updatedAt = now,
			),
		)
		return id
	}

	suspend fun update(id: String, title: String, cover: CoverStyle) {
		dao.update(id, title.trim(), cover.name, System.currentTimeMillis())
	}
	// Marks the notebook and its pages as deleted. Sync caries that to your other phone.
	suspend fun delete(id: String) {
		dao.deleteWithPages(id, System.currentTimeMillis())
	}
}

private fun NotebookEntity.toNotebook() = Notebook(
	id = id,
	title = title,
	cover = CoverStyle.entries.firstOrNull { it.name == coverStyle } ?: CoverStyle.Ink,
	createdAt = createdAt,
	locked = isLocked,
)
