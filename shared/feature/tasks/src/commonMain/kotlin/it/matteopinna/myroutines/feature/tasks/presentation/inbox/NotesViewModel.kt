package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.notes_deleted
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The ideas, notes, links and references kept from the Inbox (ADR 0024). */
class NotesViewModel(
    private val notes: NoteRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val items: StateFlow<List<Note>?> =
        notes.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun save(note: Note) = viewModelScope.launch { queue.reportFailure(notes.update(note)) }

    fun delete(note: Note) =
        viewModelScope.launch {
            val outcome = notes.delete(note.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.notes_deleted, undo = { restore(note.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }

    private fun restore(id: String) = viewModelScope.launch { queue.reportFailure(notes.restore(id)) }
}
