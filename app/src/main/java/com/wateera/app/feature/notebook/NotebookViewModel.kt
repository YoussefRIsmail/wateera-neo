package com.wateera.app.feature.notebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.NoteEntity
import com.wateera.app.data.local.ResourceEntity
import com.wateera.app.domain.repository.KnowledgeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotebookUiState(
    val notes: List<NoteEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val resourceStatusFilter: String = "ALL"
)

@HiltViewModel
class NotebookViewModel @Inject constructor(
    private val knowledgeRepo: KnowledgeRepository
) : ViewModel() {
    private val _resFilter = MutableStateFlow("ALL")

    val uiState: StateFlow<NotebookUiState> = combine(
        knowledgeRepo.observeNotes(),
        knowledgeRepo.observeResources(),
        _resFilter
    ) { notes, resources, filter ->
        val filteredRes = if (filter == "ALL") resources else resources.filter { it.status == filter }
        NotebookUiState(notes, filteredRes, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotebookUiState())

    fun selectResourceFilter(status: String) { _resFilter.value = status }
    fun addNote(title: String, content: String, area: String) = viewModelScope.launch { knowledgeRepo.saveNote(title, content, area) }
    fun updateNote(existing: NoteEntity, title: String, content: String) = viewModelScope.launch { knowledgeRepo.updateNote(existing, title, content) }
    fun togglePinNote(n: NoteEntity) = viewModelScope.launch { knowledgeRepo.togglePinNote(n) }
    fun deleteNote(id: String) = viewModelScope.launch { knowledgeRepo.deleteNote(id) }

    fun addResource(title: String, url: String, type: String) = viewModelScope.launch { knowledgeRepo.saveResource(title, url, type) }
    fun cycleResourceStatus(r: ResourceEntity) = viewModelScope.launch { knowledgeRepo.cycleResourceStatus(r) }
    fun deleteResource(id: String) = viewModelScope.launch { knowledgeRepo.deleteResource(id) }
}
