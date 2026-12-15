package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.domain.TaskShape
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.domain.followedTrips
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_moved
import it.matteopinna.myroutines.feature.calendar.resources.event_moved_with_trip
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

/**
 * When a commitment moves or changes length, the trips to and from its place move with it (asked by Matteo,
 * 2026-12-15): automatically, with "Annulla" in the message of the move.
 */
internal class TripFollower(
    private val events: EventRepository,
) {
    /** Moves the linked trips and returns how to put them back, or null when none moved. */
    suspend fun follow(place: String, before: TimeSlot?, after: TimeSlot?): (suspend () -> Unit)? {
        if (before == null || after == null || place.isBlank()) return null
        if (before == after) return null
        val from = minOf(before.start.date, after.start.date).minus(1, DateTimeUnit.DAY)
        val to = maxOf(before.end.date, after.end.date).plus(1, DateTimeUnit.DAY)
        val moves = followedTrips(events.observeBetween(from, to).first(), place, before, after)
        val moved = moves.filter { (_, trip) -> events.save(trip) is Outcome.Success }
        if (moved.isEmpty()) return null
        return { moved.forEach { (trip, _) -> events.save(trip) } }
    }

    /** As [follow], for an event: a trip itself drags nothing along. */
    suspend fun follow(before: CalendarEvent, after: CalendarEvent): (suspend () -> Unit)? =
        if (before.kind == EventKind.TRAVEL) null else follow(before.location, before.slot(), after.slot())
}

/** The start and end of a timed event, in its own wall-clock; null for an all-day one. */
internal fun CalendarEvent.slot(): TimeSlot? {
    val start = startTime ?: return null
    val end = endTime ?: return null
    return TimeSlot(LocalDateTime(startDate, start), LocalDateTime(endDate, end))
}

/** The same length, starting at [start]. */
internal fun TimeSlot.startingAt(start: LocalDateTime): TimeSlot {
    val length = end.toInstant(TimeZone.UTC) - this.start.toInstant(TimeZone.UTC)
    return TimeSlot(start, (start.toInstant(TimeZone.UTC) + length).toLocalDateTime(TimeZone.UTC))
}

/** "Spostato", or "Spostato insieme al tragitto" when trips came along. */
internal fun movedText(undoTrips: (suspend () -> Unit)?) =
    if (undoTrips == null) Res.string.event_moved else Res.string.event_moved_with_trip

/** [minutes] later, in wall-clock time. */
internal fun LocalDateTime.plusMinutes(minutes: Int): LocalDateTime =
    (toInstant(TimeZone.UTC) + minutes.minutes).toLocalDateTime(TimeZone.UTC)

/** When a task sits on the grid: its start, and its length when it has one. */
internal fun TaskShape.slot(): TimeSlot? {
    val start = LocalDateTime(day ?: return null, (minute ?: return null).toTime())
    return TimeSlot(start, start.plusMinutes(if (kind == TaskKindChoice.TIMED) minutes else 0))
}
