package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_converted
import it.matteopinna.myroutines.feature.tasks.resources.inbox_deleted
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(
    private val inbox: InboxRepository,
    private val tasks: TaskRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    /** Emits the id of a newly created task after a successful conversion from Inbox. */
    private val _openTaskEvents = Channel<String>(Channel.UNLIMITED)
    val openTaskEvents: Flow<String> = _openTaskEvents.receiveAsFlow()

    /** Emits a draft when the user chooses "Trasforma in" for a non-task type. */
    private val _conversionEvents = Channel<InboxDraft>(Channel.UNLIMITED)
    val conversionEvents: Flow<InboxDraft> = _conversionEvents.receiveAsFlow()

    val items: StateFlow<List<InboxItem>?> =
        inbox
            .observeOpen()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun capture(text: String) {
        viewModelScope.launch { queue.reportFailure(inbox.capture(text)) }
    }

    fun edit(item: InboxItem, text: String) {
        viewModelScope.launch { queue.reportFailure(inbox.updateText(item.id, text)) }
    }

    fun convertToTask(item: InboxItem) {
        viewModelScope.launch {
            val outcome = tasks.createFromInbox(item.id, TaskDetails(title = item.rawText))
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.inbox_converted, undo = { undoConversion(item.id, outcome.value) }))
                _openTaskEvents.trySend(outcome.value)
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Asks to convert an Inbox item to a non-task type (Project, Event, Routine, Goal). Empty text: no event. */
    fun convertTo(item: InboxItem, type: ConversionType) {
        if (item.rawText.isBlank()) return
        val draft = InboxDraft.of(item.id, type, item.rawText)
        _conversionEvents.trySend(draft)
    }

    fun delete(item: InboxItem) {
        viewModelScope.launch {
            val outcome = inbox.delete(item.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.inbox_deleted, undo = { restore(item.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun restore(id: String) {
        viewModelScope.launch { queue.reportFailure(inbox.restore(id)) }
    }

    private fun undoConversion(inboxId: String, taskId: String) {
        viewModelScope.launch {
            queue.reportFailure(tasks.delete(taskId))
            queue.reportFailure(inbox.reopen(inboxId))
        }
    }
}

const val STOP_TIMEOUT_MS = 5_000L
