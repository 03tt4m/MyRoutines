package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.StandaloneChecklistItem
import it.matteopinna.myroutines.database.StandaloneChecklistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** ViewModel per le checklist standalone (punto 24 spec §3). */
class StandaloneChecklistViewModel(
    private val repository: StandaloneChecklistRepository,
) : ViewModel() {
    val checklists: Flow<List<StandaloneChecklist>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun observeItems(checklistId: String): Flow<List<StandaloneChecklistItem>> =
        repository
            .observeItems(checklistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun saveChecklist(title: String) {
        viewModelScope.launch {
            repository.save(
                StandaloneChecklist(
                    id = "",
                    title = title,
                    createdAt = 0,
                    updatedAt = 0,
                    deletedAt = null,
                    version = 0,
                ),
            )
        }
    }

    fun deleteChecklist(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
        }
    }

    /** The editor's changes for one checklist; removing asks the screen to confirm first. */
    internal fun events(checklistId: String, onDelete: (String) -> Unit): ChecklistEvents =
        ChecklistEvents(
            onAdd = { title, parentId, section -> saveItem(newItem(checklistId, title, parentId, section)) },
            onToggle = { id, done -> viewModelScope.launch { repository.setItemDone(id, done) } },
            onRename = { id, title -> saveItem(newItem(checklistId, title).copy(id = id)) },
            onDelete = onDelete,
            onArrange = { places -> viewModelScope.launch { repository.arrange(checklistId, places) } },
            onReset = { viewModelScope.launch { repository.reset(checklistId) } },
        )

    private fun saveItem(item: StandaloneChecklistItem) {
        viewModelScope.launch {
            repository.saveItem(item)
        }
    }

    private fun newItem(
        checklistId: String,
        title: String,
        parentId: String? = null,
        section: String = "",
    ) = StandaloneChecklistItem(
        id = "",
        checklistId = checklistId,
        title = title,
        done = false,
        position = 0,
        createdAt = 0,
        updatedAt = 0,
        deletedAt = null,
        version = 0,
        parentId = parentId,
        section = section,
    )
}
