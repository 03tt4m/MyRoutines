package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.TRIP_ARROW
import it.matteopinna.myroutines.feature.calendar.domain.movedBy
import it.matteopinna.myroutines.feature.calendar.domain.resizedBy
import it.matteopinna.myroutines.feature.calendar.domain.tripOrigin
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

private const val DAY_MINUTES = 24 * 60
private const val SECONDS = 60

/** How long a timed event lasts; null for an all-day one. */
internal fun CalendarEvent.lengthMinutes(): Int? {
    val start = startTime ?: return null
    val end = endTime ?: return null
    return startDate.daysUntil(endDate) * DAY_MINUTES + end.minuteOfDay() - start.minuteOfDay()
}

internal fun CalendarEvent.toDraft(calendarId: String?): QuickDraft =
    QuickDraft(
        type =
            when (kind) {
                EventKind.BLOCK -> QuickType.BLOCK
                EventKind.TRAVEL -> QuickType.TRIP
                else -> QuickType.EVENT
            },
        title = title,
        day = startDate,
        minute = startTime?.minuteOfDay(),
        minutes = lengthMinutes() ?: 0,
        calendarId = calendarId,
        color = color,
        labelId = labelId,
        place = location,
        from = if (kind == EventKind.TRAVEL) tripOrigin else "",
    )

/** "Casa → Palestra": the title of a trip, from its two places. */
internal val QuickDraft.tripTitle: String get() = "${from.trim()}$TRIP_ARROW${place.trim()}"

/** This event with the title, day, time, length, colour and place of [draft]; everything else stays. */
internal fun CalendarEvent.changedTo(draft: QuickDraft): CalendarEvent {
    val days = draft.day?.let { startDate.daysUntil(it) } ?: 0
    val start = startTime?.minuteOfDay()
    val minute = draft.minute
    val minutes = if (start == null || minute == null) 0 else minute - start
    val moved = if (days == 0 && minutes == 0) this else movedBy(days, minutes)
    val length = moved.lengthMinutes()
    val sized =
        if (length == null ||
            length == draft.minutes
        ) {
            moved
        } else {
            moved.resizedBy(draft.minutes - length, atLeast = 1)
        }
    return sized.copy(
        title = if (draft.type == QuickType.TRIP) draft.tripTitle else draft.title.trim().ifEmpty { title },
        color = draft.color,
        labelId = draft.labelId,
        location = draft.place,
    )
}

/** The event a new card describes. */
internal fun QuickDraft.toEvent(zone: TimeZone): CalendarEvent {
    val start = minute ?: 0
    val end = start + minutes
    // Only a task may have no day, and a task is never turned into an event with one missing.
    val first = requireNotNull(day) { "an event needs a day" }
    return CalendarEvent(
        id = "",
        title = if (type == QuickType.TRIP) tripTitle else title.trim(),
        startDate = first,
        startTime = LocalTime.fromSecondOfDay(start * SECONDS),
        endDate = first.plus(end / DAY_MINUTES, DateTimeUnit.DAY),
        endTime = LocalTime.fromSecondOfDay(end % DAY_MINUTES * SECONDS),
        kind =
            when (type) {
                QuickType.BLOCK -> EventKind.BLOCK
                QuickType.TRIP -> EventKind.TRAVEL
                else -> EventKind.EVENT
            },
        timeZone = zone,
        color = color,
        labelId = labelId,
        location = place,
    )
}
