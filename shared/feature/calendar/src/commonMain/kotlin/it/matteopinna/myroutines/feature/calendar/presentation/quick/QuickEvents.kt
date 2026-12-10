package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.movedBy
import it.matteopinna.myroutines.feature.calendar.domain.resizedBy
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
        type = if (kind == EventKind.BLOCK) QuickType.BLOCK else QuickType.EVENT,
        title = title,
        day = startDate,
        minute = startTime?.minuteOfDay(),
        minutes = lengthMinutes() ?: 0,
        calendarId = calendarId,
        color = color,
        labelId = labelId,
    )

/** This event with the day, time, length and colour of [draft]; everything else stays. */
internal fun CalendarEvent.changedTo(draft: QuickDraft): CalendarEvent {
    val days = startDate.daysUntil(draft.day)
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
    return sized.copy(color = draft.color, labelId = draft.labelId)
}

/** The event a new card describes. */
internal fun QuickDraft.toEvent(zone: TimeZone): CalendarEvent {
    val start = minute ?: 0
    val end = start + minutes
    return CalendarEvent(
        id = "",
        title = title.trim(),
        startDate = day,
        startTime = LocalTime.fromSecondOfDay(start * SECONDS),
        endDate = day.plus(end / DAY_MINUTES, DateTimeUnit.DAY),
        endTime = LocalTime.fromSecondOfDay(end % DAY_MINUTES * SECONDS),
        kind = if (type == QuickType.BLOCK) EventKind.BLOCK else EventKind.EVENT,
        timeZone = zone,
        color = color,
        labelId = labelId,
    )
}
