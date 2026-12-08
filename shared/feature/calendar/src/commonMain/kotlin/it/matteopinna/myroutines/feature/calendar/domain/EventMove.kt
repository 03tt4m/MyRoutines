package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

/**
 * What dragging (or an accessibility action) can move: single events and blocks, not series or other layers.
 * A Google event moves only when [CalendarItem.editable]; an occurrence of a Google series moves alone, as in
 * its editor (ADR 0008).
 */
val CalendarItem.isMovable: Boolean
    get() =
        when (ref) {
            is ItemRef.Event -> !recurring && type in MOVABLE_TYPES

            is ItemRef.Google -> editable

            // A task at a time, confirmed or only proposed.
            is ItemRef.Task -> !allDay && !done && (type == ItemType.PLANNED_TASK || type == ItemType.BLOCK)

            else -> false
        }

private val MOVABLE_TYPES = setOf(ItemType.EVENT, ItemType.BLOCK, ItemType.BUFFER, ItemType.TRAVEL)

/**
 * The event shifted by whole [days] and [minutes], in its own wall-clock. All-day events only change day.
 * A block made by the Planner becomes the user's once moved by hand, so the next proposal does not replace it.
 */
fun CalendarEvent.movedBy(days: Int, minutes: Int): CalendarEvent {
    val start = startTime
    val end = endTime
    val owned = if (origin == EventOrigin.PLANNER) EventOrigin.USER else origin
    if (start == null || end == null) {
        return copy(
            startDate = startDate.plus(days, DateTimeUnit.DAY),
            endDate = endDate.plus(days, DateTimeUnit.DAY),
            origin = owned,
        )
    }
    val shift = days * MINUTES_PER_DAY + minutes
    val newStart = LocalDateTime(startDate, start).shifted(shift)
    val newEnd = LocalDateTime(endDate, end).shifted(shift)
    return copy(
        startDate = newStart.date,
        startTime = newStart.time,
        endDate = newEnd.date,
        endTime = newEnd.time,
        origin = owned,
    )
}

// Pure wall-clock arithmetic: UTC has no daylight saving gaps to trip over.
private fun LocalDateTime.shifted(minutes: Int): LocalDateTime =
    (toInstant(TimeZone.UTC) + minutes.minutes).toLocalDateTime(TimeZone.UTC)
