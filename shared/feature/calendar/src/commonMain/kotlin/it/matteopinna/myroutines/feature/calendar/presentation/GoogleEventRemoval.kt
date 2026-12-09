package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.feature.calendar.resources.google_hidden
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Removes the event from the app only, with an undo. */
internal fun CoroutineScope.hideEvent(
    repository: GoogleEventRepository,
    id: String,
    queue: MessageQueue,
    onDone: () -> Unit,
) {
    launch {
        repository.setHidden(id, true)
        queue.send(UserMessage(Res.string.google_hidden) { launch { repository.setHidden(id, false) } })
        onDone()
    }
}

/** Deletes the event from the app and from Google, with an undo. */
internal fun CoroutineScope.deleteEvent(
    repository: GoogleEventRepository,
    id: String,
    queue: MessageQueue,
    onDone: () -> Unit,
) {
    launch {
        val outcome = repository.delete(id)
        if (outcome is Outcome.Failure) return@launch queue.reportFailure(outcome)
        queue.send(UserMessage(Res.string.event_deleted) { launch { queue.reportFailure(repository.undoDelete(id)) } })
        onDone()
    }
}
