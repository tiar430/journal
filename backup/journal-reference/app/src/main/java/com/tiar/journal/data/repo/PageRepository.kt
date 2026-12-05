package com.tiar.journal.data.repo

import com.tiar.journal.data.SortKey
import com.tiar.journal.data.db.BlockEntity
import com.tiar.journal.data.db.PageDao
import com.tiar.journal.data.db.PageEntity
import com.tiar.journal.templates.BlockSpec
import com.tiar.journal.templates.Placeholders
import com.tiar.journal.templates.Template
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

enum class BlockType {
    Heading, Text, Check, Bullet, Divider, Photo;

    // Divider and Photo hold no words, so the typing tools skip them.
    val hasText: Boolean get() = this != Divider && this != Photo
}

// One row in a notebook's page list.
data class PageSummary(
    val id: String,
    val title: String,
    val preview: String?,
    val createdAt: Long,
    val cover: String? = null,
)

data class Block(
    val id: String,
    val type: BlockType,
    val text: String,
    val checked: Boolean,
    val sortKey: String,
    val marks: String = "",
)

// Everything the editor needs to open a page.
data class PageContent(
    val id: String,
    val title: String,
    val background: String,
    val createdAt: Long,
    val blocks: List<Block>,
)

class PageRepository(private val dao: PageDao) {

    fun observePages(notebookId: String): Flow<List<PageSummary>> =
        dao.observePages(notebookId).map { rows ->
            rows.map { PageSummary(it.page.id, it.page.title, it.preview, it.page.createdAt, it.cover) }
        }

    // New pages go to the top of the list. Each starts with one empty paragraph.
    suspend fun createPage(notebookId: String): String {
        val now = System.currentTimeMillis()
        val pageId = UUID.randomUUID().toString()
        dao.insertPage(
            PageEntity(
                id = pageId,
                notebookId = notebookId,
                title = "",
                sortKey = SortKey.between(null, dao.firstSortKey(notebookId)),
                createdAt = now,
                updatedAt = now,
            ),
        )
        dao.upsertBlocks(
            listOf(
                BlockEntity(
                    id = UUID.randomUUID().toString(),
                    pageId = pageId,
                    sortKey = SortKey.between(null, null),
                    type = BlockType.Text.name,
                    text = "",
                    updatedAt = now,
                ),
            ),
        )
        return pageId
    }

    // A new page built from a template: its title, paper and blocks, with placeholders filled in.
    // pinTo puts the page on that calendar day instead of the day you create it.
    suspend fun createFromTemplate(
        notebookId: String,
        template: Template,
        today: LocalDate = LocalDate.now(),
        pinTo: LocalDate? = null,
    ): String {
        val now = System.currentTimeMillis()
        val pageId = UUID.randomUUID().toString()
        dao.insertPage(
            PageEntity(
                id = pageId,
                notebookId = notebookId,
                title = Placeholders.fill(template.pageTitle, today, template.prompts),
                date = pinTo?.toString(),
                background = template.background.name,
                templateId = template.id,
                sortKey = SortKey.between(null, dao.firstSortKey(notebookId)),
                createdAt = now,
                updatedAt = now,
            ),
        )
        var key: String? = null
        val blocks = template.blocks.map { spec ->
            val sortKey = SortKey.between(key, null)
            key = sortKey
            val (type, text) = when (spec) {
                is BlockSpec.Heading -> BlockType.Heading to spec.text
                is BlockSpec.Text -> BlockType.Text to spec.text
                is BlockSpec.Check -> BlockType.Check to spec.text
                is BlockSpec.Bullet -> BlockType.Bullet to spec.text
                BlockSpec.Divider -> BlockType.Divider to ""
            }
            BlockEntity(
                id = UUID.randomUUID().toString(),
                pageId = pageId,
                sortKey = sortKey,
                type = type.name,
                text = Placeholders.fill(text, today, template.prompts),
                updatedAt = now,
            )
        }
        dao.upsertBlocks(blocks)
        return pageId
    }

    suspend fun loadPage(pageId: String): PageContent? {
        val page = dao.getPage(pageId) ?: return null
        val blocks = dao.getBlocks(pageId).map { row ->
            Block(
                id = row.id,
                type = BlockType.entries.firstOrNull { it.name == row.type } ?: BlockType.Text,
                text = row.text,
                checked = row.checked,
                sortKey = row.sortKey,
                marks = row.marks,
            )
        }
        return PageContent(page.id, page.title, page.background, page.createdAt, blocks)
    }

    suspend fun saveTitle(pageId: String, title: String) {
        dao.updateTitle(pageId, title, System.currentTimeMillis())
    }

    suspend fun saveBackground(pageId: String, background: String) {
        dao.updateBackground(pageId, background, System.currentTimeMillis())
    }

    suspend fun deletePage(pageId: String) {
        dao.deletePage(pageId, System.currentTimeMillis())
    }

    suspend fun saveBlocks(pageId: String, blocks: List<Block>) {
        if (blocks.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsertBlocks(
            blocks.map {
                BlockEntity(
                    id = it.id,
                    pageId = pageId,
                    sortKey = it.sortKey,
                    type = it.type.name,
                    text = it.text,
                    checked = it.checked,
                    marks = it.marks,
                    updatedAt = now,
                )
            },
        )
    }

    suspend fun deleteBlocks(ids: List<String>) {
        if (ids.isEmpty()) return
        dao.deleteBlocks(ids, System.currentTimeMillis())
    }
}
