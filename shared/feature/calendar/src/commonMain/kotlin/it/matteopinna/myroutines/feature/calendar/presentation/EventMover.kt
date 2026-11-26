package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.isMovable
import it.matteopinna.myroutines.feature.calendar.domain.movedBy
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_moved
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Moves an event after a drag or an accessibility action and offers "Annulla". Shared by Calendar and Planner. */
internal class EventMover(
    private val events: EventRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun move(item: CalendarItem, days: Int, minutes: Int) {
        val ref = item.ref as? ItemRef.Event ?: return
        if (!item.isMovable || (days == 0 && minutes == 0)) return
        scope.launch {
            val before = events.observe(ref.id).first()
            if (before == null || before.recurrence.repeats) return@launch
            val after = before.movedBy(days, minutes)
            val error: AppError? = after.validate()
            if (error != null) {
                queue.reportFailure(Outcome.Failure(error))
                return@launch
            }
            val saved = events.save(after)
            if (saved is Outcome.Success) {
                queue.send(UserMessage(Res.string.event_moved, undo = { restore(before) }))
            } else {
                queue.reportFailure(saved)
            }
        }
    }

    private fun restore(before: CalendarEvent) {
        scope.launch { queue.reportFailure(events.save(before)) }
    }
}

/** Minutes the drag snaps to. */
internal const val DRAG_SNAP_MINUTES = 15

/**
 * Converts a drag distance in pixels to a move: whole days across columns and minutes down the hour grid,
 * snapped to [DRAG_SNAP_MINUTES]. With a single column there are no days to cross.
 */
internal fun dragToMove(dxPx: Float, dyPx: Float, hourPx: Float, columnPx: Float, columns: Int): Pair<Int, Int> {
    val days = if (columns > 1 && columnPx > 0f) (dxPx / columnPx).roundToInt() else 0
    val rawMinutes = dyPx / hourPx * MINUTES_PER_HOUR
    val minutes = (rawMinutes / DRAG_SNAP_MINUTES).roundToInt() * DRAG_SNAP_MINUTES
    return days to minutes
}

private const val MINUTES_PER_HOUR = 60
