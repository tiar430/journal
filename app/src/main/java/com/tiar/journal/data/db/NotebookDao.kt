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

	@Query("SELECT sortKey FROM notebook ORDER BY sortKey DESC LIMIT 1")
	suspend fun lastSortKey(): String?

	@Insert
	suspend fun insert(notebook: NotebookEntity)
}
