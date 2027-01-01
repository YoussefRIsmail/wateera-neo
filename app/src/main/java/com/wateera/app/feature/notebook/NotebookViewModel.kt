package com.wateera.app.feature.notebook

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.NoteEntity
import com.wateera.app.data.local.ResourceEntity
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.repository.KnowledgeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class NotebookUiState(
    val notes: List<NoteEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val resourceStatusFilter: String = "ALL"
)

@HiltViewModel
class NotebookViewModel @Inject constructor(
    private val knowledgeRepo: KnowledgeRepository,
    private val trashCoordinator: TrashUndoCoordinator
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
    fun deleteNote(note: NoteEntity) = viewModelScope.launch {
        knowledgeRepo.deleteNote(note.id)
        trashCoordinator.notifyDeleted("NOTE", note.id, note.title, note.lifeArea)
    }

    fun openOrCreateLinkedNote(targetTitle: String, onReady: (NoteEntity) -> Unit) = viewModelScope.launch {
        val clean = targetTitle.trim()
        if (clean.isBlank()) return@launch
        val existing = knowledgeRepo.observeNotes().first().firstOrNull { it.title.equals(clean, ignoreCase = true) }
        if (existing != null) {
            onReady(existing)
        } else {
            knowledgeRepo.saveNote(clean, "", "Learning")
            val created = knowledgeRepo.observeNotes().first().firstOrNull { it.title.equals(clean, ignoreCase = true) }
            if (created != null) onReady(created)
        }
    }

    fun addResource(title: String, url: String, type: String) = viewModelScope.launch { knowledgeRepo.saveResource(title, url, type) }
    fun cycleResourceStatus(r: ResourceEntity) = viewModelScope.launch { knowledgeRepo.cycleResourceStatus(r) }
    fun deleteResource(res: ResourceEntity) = viewModelScope.launch {
        knowledgeRepo.deleteResource(res.id)
        trashCoordinator.notifyDeleted("RESOURCE", res.id, res.title, res.type)
    }
}
