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
import it.matteopinna.myroutines.feature.calendar.domain.MIN_RESIZE_MINUTES
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.domain.TaskShape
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
    private val tasks: QuickTasks?,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val series: SeriesChanges,
) {
    fun resize(item: CalendarItem, minutes: Int) {
        if (!item.isResizable || minutes == 0) return
        if (item.ref is ItemRef.TaskForecast) return series.withTask(item) { resize(it, minutes) }
        scope.launch {
            when (val ref = item.ref) {
                is ItemRef.Event -> resizeEvent(ref, minutes)
                is ItemRef.Google -> resizeGoogle(ref.id, minutes)
                is ItemRef.Task -> resizeTask(ref.id, item, minutes)
                else -> Unit
            }
        }
    }

    private suspend fun resizeEvent(ref: ItemRef.Event, minutes: Int) {
        val before = events.observe(ref.id).first() ?: return
        if (before.recurrence.repeats) return series.event(before, ref.occurrence) { it.resizedBy(minutes) }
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
        if (before.occurrence) return series.google(id, before, after)
        val saved = google.update(id, after)
        if (saved is Outcome.Success) {
            queue.send(UserMessage(Res.string.event_resized, undo = { undoGoogle(id, before.event) }))
        } else {
            queue.reportFailure(saved)
        }
    }

    /** A task made longer or shorter takes the duration shown, and so becomes one with a duration. */
    private suspend fun resizeTask(id: String, item: CalendarItem, minutes: Int) {
        val before = tasks?.load(id) ?: return
        val shown = item.minutesOn(item.start.date)
        val length = (shown.last - shown.first + minutes).coerceAtLeast(MIN_RESIZE_MINUTES)
        val after = before.copy(kind = TaskKindChoice.TIMED, minutes = length)
        if (series.task(id, after)) return
        val saved = tasks.save(id, after)
        if (saved is Outcome.Success) {
            queue.send(UserMessage(Res.string.event_resized, undo = { undoTask(id, before) }))
        } else {
            queue.reportFailure(saved)
        }
    }

    private fun undoTask(id: String, before: TaskShape) {
        scope.launch { tasks?.save(id, before)?.let(queue::reportFailure) }
    }

    private fun undoEvent(before: CalendarEvent) {
        scope.launch { queue.reportFailure(events.save(before)) }
    }

    private fun undoGoogle(id: String, before: CalendarEvent) {
        scope.launch { queue.reportFailure(google.update(id, before)) }
    }
}
