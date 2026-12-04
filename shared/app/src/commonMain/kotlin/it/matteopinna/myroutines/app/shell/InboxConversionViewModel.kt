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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxConversionViewModel(
    private val inbox: InboxRepository,
    private val projects: ProjectRepository,
    private val events: EventRepository,
    private val routines: RoutineRepository,
    private val goals: GoalRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    /** Segna la voce inbox come convertita e mostra avviso con Annulla. */
    fun saved(draft: InboxDraft, createdId: String) {
        viewModelScope.launch {
            val outcome = inbox.markConverted(draft.itemId, draft.type, createdId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        text = Res.string.inbox_converted,
                        undo = { undo(draft, createdId) },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Annulla la conversione: elimina l'elemento creato e riapre la voce in Inbox. */
    private fun undo(draft: InboxDraft, createdId: String) {
        viewModelScope.launch {
            when (draft.type) {
                ConversionType.PROJECT -> projects.delete(createdId)
                ConversionType.EVENT -> events.delete(createdId)
                ConversionType.ROUTINE -> routines.delete(createdId)
                ConversionType.GOAL -> goals.delete(createdId)
            }
            inbox.reopen(draft.itemId)
        }
    }
}