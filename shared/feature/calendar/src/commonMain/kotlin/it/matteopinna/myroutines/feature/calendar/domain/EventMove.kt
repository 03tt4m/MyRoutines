package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

/**
 * What dragging (or an accessibility action) can move: events and blocks, not other layers. A Google event
 * moves only when [CalendarItem.editable]. For something that repeats the app then asks which occurrences move.
 */
val CalendarItem.isMovable: Boolean
    get() =
        when (ref) {
            is ItemRef.Event -> type in MOVABLE_TYPES

            is ItemRef.Google -> editable

            // A task at a time, confirmed or only proposed.
            is ItemRef.Task -> !allDay && !done && !missed && (type == ItemType.PLANNED_TASK || type == ItemType.BLOCK)

            is ItemRef.TaskForecast -> !allDay && type == ItemType.PLANNED_TASK

            else -> false
        }

/** What the bottom edge can stretch: an event or block of the app, or a Google event the user may change. */
val CalendarItem.isResizable: Boolean
    get() =
        when (ref) {
            is ItemRef.Event -> !allDay && type in MOVABLE_TYPES
            is ItemRef.Google -> editable && !allDay
            is ItemRef.Task -> !allDay && !done && !missed && type == ItemType.PLANNED_TASK
            is ItemRef.TaskForecast -> !allDay && type == ItemType.PLANNED_TASK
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

/** The occurrence of this series that starts on [day], as the editor and the quick card show it. */
fun CalendarEvent.onOccurrence(day: LocalDate): CalendarEvent = movedBy(startDate.daysUntil(day), 0)

/** The event with its end moved by [minutes], never earlier than [MIN_RESIZE_MINUTES] after the start. */
fun CalendarEvent.resizedBy(minutes: Int, atLeast: Int = MIN_RESIZE_MINUTES): CalendarEvent {
    val start = startTime ?: return this
    val end = endTime ?: return this
    val from = LocalDateTime(startDate, start)
    val moved = LocalDateTime(endDate, end).shifted(minutes)
    val newEnd = if (moved < from.shifted(atLeast)) from.shifted(atLeast) else moved
    val owned = if (origin == EventOrigin.PLANNER) EventOrigin.USER else origin
    return copy(endDate = newEnd.date, endTime = newEnd.time, origin = owned)
}

const val MIN_RESIZE_MINUTES = 15

// Pure wall-clock arithmetic: UTC has no daylight saving gaps to trip over.
private fun LocalDateTime.shifted(minutes: Int): LocalDateTime =
    (toInstant(TimeZone.UTC) + minutes.minutes).toLocalDateTime(TimeZone.UTC)
