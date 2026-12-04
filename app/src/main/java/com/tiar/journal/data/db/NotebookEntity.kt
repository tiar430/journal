package com.tiar.journal.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "notebook")
data class NotebookEntity(
	@PrimaryKey val id: String,
	val title: String,
	val coverStyle: String,
	val isLocked: Boolean = false,
	val sortKey: String,
	val createdAt: Long,
	val updatedAt: Long,
	val deletedAt: Long? = null,
	val dirty: Boolean = true,
)
