package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ConflictSeverity
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.isMovable
import it.matteopinna.myroutines.feature.calendar.domain.movedBy
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_moved
import it.matteopinna.myroutines.feature.calendar.resources.event_moved_over
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.math.roundToInt

/**
 * Moves an event after a drag or an accessibility action and offers "Annulla". Shared by Calendar and Planner.
 * A move onto an appointment, a Google event or a trip says so in the message (spec §8 conflicts), so the
 * user can undo it; lighter overlaps keep the plain message.
 */
internal class EventMover(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
    feed: CalendarFeed,
    private val planner: PlannerSource,
    zones: ZoneProvider,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val series: SeriesChanges,
    private val tasks: QuickTasks?,
) {
    private val finder = ConflictFinder(events, feed, planner, zones)

    fun move(item: CalendarItem, days: Int, minutes: Int) {
        if (!item.isMovable || (days == 0 && minutes == 0)) return
        if (item.ref is ItemRef.TaskForecast) return series.withTask(item) { move(it, days, minutes) }
        when (val ref = item.ref) {
            is ItemRef.Event -> moveEvent(ref, days, minutes)
            is ItemRef.Google -> moveGoogle(ref, days, minutes)
            is ItemRef.Task -> moveTask(ref.id, item, days, minutes)
            else -> Unit
        }
    }

    /** Dragging a task is choosing its time (ADR 0046). */
    private fun moveTask(id: String, item: CalendarItem, days: Int, minutes: Int) {
        val day = item.start.date.plus(days, DateTimeUnit.DAY)
        val minute = (item.start.hour * MINUTES_PER_HOUR + item.start.minute + minutes).coerceIn(0, LAST_MINUTE)
        scope.launch {
            // Dragging a repeating task to another hour asks which ones move; a proposal is only today's plan.
            if (item.type == ItemType.PLANNED_TASK) {
                val shape = tasks?.load(id)?.copy(day = day, minute = minute)
                if (shape != null && series.task(id, shape)) return@launch
            }
            val outcome = planner.planAt(id, day, minute)
            if (outcome is Outcome.Success) {
                val back = item.start.hour * MINUTES_PER_HOUR + item.start.minute
                // A proposal had no time of its own: undoing leaves only the day it had on screen.
                val earlier = back.takeIf { item.type == ItemType.PLANNED_TASK }
                queue.send(
                    UserMessage(Res.string.event_moved, undo = {
                        scope.launch { queue.reportFailure(planner.planAt(id, item.start.date, earlier)) }
                    }),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Written to the cache at once and sent to Google by the calendar sync, like an edit (ADR 0008). */
    private fun moveGoogle(ref: ItemRef.Google, days: Int, minutes: Int) {
        scope.launch {
            val before = google.observe(ref.id).first()
            if (before == null || !before.editable || before.guests > 0) return@launch
            val after = before.event.movedBy(days, minutes)
            if (before.occurrence && after.validate() == null) return@launch series.google(ref.id, before, after)
            val error: AppError? = after.validate()
            if (error != null) {
                queue.reportFailure(Outcome.Failure(error))
                return@launch
            }
            val saved = google.update(ref.id, after)
            if (saved is Outcome.Success) {
                queue.send(
                    movedMessage(after, googleRef(ref.id)) {
                        scope.launch { queue.reportFailure(google.update(ref.id, before.event)) }
                    },
                )
            } else {
                queue.reportFailure(saved)
            }
        }
    }

    private fun moveEvent(ref: ItemRef.Event, days: Int, minutes: Int) {
        scope.launch {
            val before = events.observe(ref.id).first()
            if (before == null) return@launch
            if (before.recurrence.repeats) {
                return@launch series.event(before, ref.occurrence) { it.movedBy(days, minutes) }
            }
            val task = before.taskId
            if (task != null && before.origin == EventOrigin.PLANNER) {
                confirmProposal(task, before, before.movedBy(days, minutes))
                return@launch
            }
            val after = before.movedBy(days, minutes)
            val error: AppError? = after.validate()
            if (error != null) {
                queue.reportFailure(Outcome.Failure(error))
                return@launch
            }
            val saved = events.save(after)
            if (saved is Outcome.Success) {
                queue.send(movedMessage(after, eventRef(ref.id)) { restore(before) })
            } else {
                queue.reportFailure(saved)
            }
        }
    }

    /** Dragging a stored proposal confirms the task at its new time; undo brings back the proposal. */
    private suspend fun confirmProposal(task: String, before: CalendarEvent, after: CalendarEvent) {
        val time = after.startTime ?: return
        val outcome = planner.planAt(task, after.startDate, time.hour * MINUTES_PER_HOUR + time.minute)
        if (outcome !is Outcome.Success) {
            queue.reportFailure(outcome)
            return
        }
        queue.reportFailure(events.delete(before.id))
        queue.send(
            UserMessage(Res.string.event_moved, undo = {
                scope.launch {
                    queue.reportFailure(planner.planAt(task, before.startDate, null))
                    queue.reportFailure(events.restore(before.id))
                }
            }),
        )
    }

    private suspend fun movedMessage(
        moved: CalendarEvent,
        isSelf: (ItemRef) -> Boolean,
        undo: () -> Unit,
    ): UserMessage {
        val serious =
            finder
                .observe(moved, isSelf)
                .first()
                .conflicts
                .filter { it.severity == ConflictSeverity.SERIOUS }
        if (serious.isEmpty()) return UserMessage(Res.string.event_moved, undo = undo)
        val titles = serious.map { it.title }.distinct().joinToString(", ")
        return UserMessage(Res.string.event_moved_over, args = listOf(titles), undo = undo)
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
private const val LAST_MINUTE = 24 * 60 - DRAG_SNAP_MINUTES
