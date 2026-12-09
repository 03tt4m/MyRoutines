package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.isResizable
import it.matteopinna.myroutines.feature.calendar.domain.resizedBy
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_resized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Changes the length of an event after its bottom edge is dragged, and offers "Annulla". */
internal class EventResizer(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun resize(item: CalendarItem, minutes: Int) {
        if (!item.isResizable || minutes == 0) return
        scope.launch {
            when (val ref = item.ref) {
                is ItemRef.Event -> resizeEvent(ref.id, minutes)
                is ItemRef.Google -> resizeGoogle(ref.id, minutes)
                else -> Unit
            }
        }
    }

    private suspend fun resizeEvent(id: String, minutes: Int) {
        val before = events.observe(id).first() ?: return
        if (before.recurrence.repeats) return
        val after = before.resizedBy(minutes)
        val error: AppError? = after.validate()
        if (error != null) return queue.reportFailure(Outcome.Failure(error))
        val saved = events.save(after)
        if (saved is Outcome.Success) {
            queue.send(UserMessage(Res.string.event_resized, undo = { undoEvent(before) }))
        } else {
            queue.reportFailure(saved)
        }
    }

    private suspend fun resizeGoogle(id: String, minutes: Int) {
        val before = google.observe(id).first() ?: return
        if (!before.editable || before.guests > 0) return
        val after = before.event.resizedBy(minutes)
        val error: AppError? = after.validate()
        if (error != null) return queue.reportFailure(Outcome.Failure(error))
        val saved = google.update(id, after)
        if (saved is Outcome.Success) {
            queue.send(UserMessage(Res.string.event_resized, undo = { undoGoogle(id, before.event) }))
        } else {
            queue.reportFailure(saved)
        }
    }

    private fun undoEvent(before: CalendarEvent) {
        scope.launch { queue.reportFailure(events.save(before)) }
    }

    private fun undoGoogle(id: String, before: CalendarEvent) {
        scope.launch { queue.reportFailure(google.update(id, before)) }
    }
}
