package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.ChecklistProgress
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.StandaloneChecklistItem
import it.matteopinna.myroutines.database.StandaloneChecklistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

/** ViewModel per le checklist standalone (punto 24 spec §3). */
class StandaloneChecklistViewModel(
    private val repository: StandaloneChecklistRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    init {
        // Lists that clear their ticks every day or week do it when the app is opened in a new period.
        viewModelScope.launch { repository.resetDue(clock.today(zones.current())) }
    }

    val progress: Flow<Map<String, ChecklistProgress>> =
        repository.observeProgress().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            emptyMap(),
        )

    val checklists: Flow<List<StandaloneChecklist>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun observeItems(checklistId: String): Flow<List<StandaloneChecklistItem>> =
        repository
            .observeItems(checklistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Saves a new list with the items typed in the form; [onSaved] gets its id. */
    fun create(draft: StandaloneChecklist, itemTitles: List<String>, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val saved = repository.save(draft)
            if (saved is Outcome.Success) {
                itemTitles.forEach { repository.saveItem(newItem(saved.value, it)) }
                onSaved(saved.value)
            }
        }
    }

    /** Saves the changes to an existing list. */
    fun update(checklist: StandaloneChecklist) {
        viewModelScope.launch { repository.save(checklist) }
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
