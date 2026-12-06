package com.tiar.journal.navigation

import androidx.lifecycle.ViewModel
import com.tiar.journal.data.repo.NotebookRepository
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.templates.TemplateCatalog
import kotlinx.coroutines.flow.first

// The work behind dump and New page: which notebook gets the page, and the page itself.
class QuickActionsViewModel(
	private val notebooks: NotebookRepository,
	private val pages: PageRepository,
	private val templates: TemplateCatalog,
): ViewModel() {

	// The notebook you have open, or else your first notebook without a lock. Null when you have none.
	suspend fun targetNotebook(openNotebookId: String?): String? {
		val all = notebooks.observeNotebooks().first()
		return all.firstOrNull { it.id == openNotebookId }?.id
			?: all.firstOrNull { !it.locked }?.id
	}

	// A new page from the Brain dump template. Null if the template file is missing.
	suspend fun brainDump(notebookId: String): String? {
		val template = templates.all().firstOrNull { it.id == BRAIN_DUMP } ?: return null
		return pages.createFromTemplate(notebookId, template)
	}

	private companion object {
		const val BRAIN_DUMP = "brain-dump"
	}
}
