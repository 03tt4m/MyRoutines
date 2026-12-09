package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.domain.NoteRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.notes_deleted
import it.matteopinna.myroutines.feature.tasks.resources.notes_moved
import it.matteopinna.myroutines.feature.tasks.resources.notes_task_made
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** The ideas, notes, links and references kept from the Inbox (ADR 0024). */
class NotesViewModel(
    private val notes: NoteRepository,
    private val inbox: InboxRepository,
    private val tasks: TaskRepository,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val items: StateFlow<List<Note>?> =
        notes.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A blank note for Appunti: it has no id until it is saved. */
    fun newNote() = Note("", NoteKind.NOTE, "", "", "", clock.now())

    /** Saves a note that already exists, or creates it when it has no id yet (written in Appunti). */
    fun save(note: Note) =
        viewModelScope.launch {
            if (note.id.isEmpty()) {
                queue.reportFailure(notes.create(note.kind, note.title, note.body, note.url))
            } else {
                queue.reportFailure(notes.update(note))
            }
        }

    /** Puts the note back in the Inbox, to be sorted again; the note is deleted and Annulla brings it back. */
    fun backToInbox(note: Note) =
        viewModelScope.launch {
            val captured = inbox.capture(note.text())
            if (captured !is Outcome.Success) {
                queue.reportFailure(captured)
                return@launch
            }
            val outcome = notes.delete(note.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.notes_moved, undo = { undoMove(note.id, captured.value.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }

    /** Makes a task with the note's title and text; the note is deleted and Annulla brings it back. */
    fun toTask(note: Note) =
        viewModelScope.launch {
            val created =
                tasks.create(
                    TaskDetails(
                        title = note.title,
                        notes =
                            listOf(note.body, note.url)
                                .filter {
                                    it.isNotBlank()
                                }.joinToString("\n"),
                    ),
                )
            if (created !is Outcome.Success) {
                queue.reportFailure(created)
                return@launch
            }
            val outcome = notes.delete(note.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.notes_task_made, undo = { undoTask(note.id, created.value) }))
            } else {
                queue.reportFailure(outcome)
            }
        }

    private fun undoMove(noteId: String, inboxId: String) =
        viewModelScope.launch {
            queue.reportFailure(inbox.delete(inboxId))
            queue.reportFailure(notes.restore(noteId))
        }

    private fun undoTask(noteId: String, taskId: String) =
        viewModelScope.launch {
            queue.reportFailure(tasks.delete(taskId))
            queue.reportFailure(notes.restore(noteId))
        }

    fun delete(note: Note) =
        viewModelScope.launch {
            val outcome = notes.delete(note.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.notes_deleted, undo = { restore(note.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }

    private fun Note.text() = listOf(title, body, url).filter { it.isNotBlank() }.joinToString("\n")

    private fun restore(id: String) = viewModelScope.launch { queue.reportFailure(notes.restore(id)) }
}
