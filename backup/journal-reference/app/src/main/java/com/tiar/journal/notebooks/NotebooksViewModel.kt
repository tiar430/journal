package com.tiar.journal.notebooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tiar.journal.data.repo.CoverStyle
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.data.repo.NotebookRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Holds the notebook list for the screen and survives screen rotation and folding.
class NotebooksViewModel(private val repository: NotebookRepository) : ViewModel() {

    // null means the first database read has not finished yet.
    val notebooks: StateFlow<List<Notebook>?> = repository.observeNotebooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun create(title: String, cover: CoverStyle) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createNotebook(title, cover)
        }
    }
}
