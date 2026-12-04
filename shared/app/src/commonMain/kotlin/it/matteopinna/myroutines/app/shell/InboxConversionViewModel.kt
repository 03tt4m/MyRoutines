package it.matteopinna.myroutines.app.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.inbox_converted
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Closes a conversion once the section's editor has saved the new element (the Inbox only prepares the draft). */
class InboxConversionViewModel(
    private val inbox: InboxRepository,
    private val projects: ProjectRepository,
    private val events: EventRepository,
    private val routines: RoutineRepository,
    private val goals: GoalRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    private val mutableUndone = Channel<Unit>(Channel.UNLIMITED)

    /** A conversion was undone: the capture is back in the Inbox. */
    val undone: Flow<Unit> = mutableUndone.receiveAsFlow()

    /** Marks the capture as converted and offers Annulla. */
    fun saved(draft: InboxDraft, createdId: String) {
        viewModelScope.launch {
            val outcome = inbox.markConverted(draft.itemId, draft.type, createdId)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.inbox_converted, undo = { undo(draft, createdId) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Deletes the new element and reopens the capture; if the element stays, so does the conversion. */
    private fun undo(draft: InboxDraft, createdId: String) {
        viewModelScope.launch {
            val deleted =
                when (draft.type) {
                    ConversionType.PROJECT -> projects.delete(createdId)
                    ConversionType.EVENT -> events.delete(createdId)
                    ConversionType.ROUTINE -> routines.delete(createdId)
                    ConversionType.GOAL -> goals.delete(createdId)
                }
            if (deleted is Outcome.Failure) return@launch queue.reportFailure(deleted)
            val reopened = inbox.reopen(draft.itemId)
            if (reopened is Outcome.Failure) return@launch queue.reportFailure(reopened)
            mutableUndone.send(Unit)
        }
    }
}
