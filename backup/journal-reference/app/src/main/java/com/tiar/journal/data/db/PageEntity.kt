package com.tiar.journal.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// One page inside a notebook.
@Serializable
@Entity(tableName = "page", indices = [Index("notebookId")])
data class PageEntity(
    @PrimaryKey val id: String,
    val notebookId: String,
    val title: String,
    val date: String? = null,
    val background: String = "Plain",
    // The template this page was made from, or null for a blank page.
    val templateId: String? = null,
    val sortKey: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
)

// One block on a page: a heading, a paragraph, a checklist item, a bullet or a divider.
@Serializable
@Entity(tableName = "block", indices = [Index("pageId")])
data class BlockEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val sortKey: String,
    val type: String,
    val text: String,
    val checked: Boolean = false,
    // Bold, italic, underline and highlight ranges, for example B:0:5,I:3:9
    @ColumnInfo(defaultValue = "") val marks: String = "",
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
)

// A page row plus its first line of writing and first photo, for the page list.
data class PageWithPreview(
    @Embedded val page: PageEntity,
    val preview: String?,
    val cover: String?,
)
