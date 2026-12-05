package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

private const val DEFAULT_START_HOUR = 9
private const val DEFAULT_END_HOUR = 10

/** All-day drops the times; timed gets 9:00-10:00 on the start day. Shared by the internal and Google editors. */
fun CalendarEvent.withAllDay(allDay: Boolean): CalendarEvent =
    if (allDay) {
        copy(startTime = null, endTime = null)
    } else {
        copy(
            startTime = LocalTime(DEFAULT_START_HOUR, 0),
            endTime = LocalTime(DEFAULT_END_HOUR, 0),
            endDate = startDate,
        )
    }

/** Moving the start keeps the length, as in every calendar. */
fun CalendarEvent.withStart(date: LocalDate, time: LocalTime?): CalendarEvent {
    val startTime = startTime
    val endTime = endTime
    if (time == null || startTime == null || endTime == null) {
        return copy(startDate = date, endDate = date.plus(spanDays, DateTimeUnit.DAY))
    }
    val length =
        LocalDateTime(endDate, endTime).toInstant(timeZone) - LocalDateTime(startDate, startTime).toInstant(timeZone)
    val end = LocalDateTime(date, time).toInstant(timeZone).plus(length).toLocalDateTime(timeZone)
    return copy(startDate = date, startTime = time, endDate = end.date, endTime = end.time)
}

/** Moves the whole external series by the same day delta as the selected occurrence. */
fun CalendarEvent.withSeriesStart(date: LocalDate, time: LocalTime?): CalendarEvent {
    val shift = startDate.daysUntil(date)
    val movedRule =
        recurrence.copy(
            days =
                if (recurrence.frequency == Frequency.WEEKLY) {
                    recurrence.days.mapTo(mutableSetOf()) { day -> DayOfWeek.entries[(day.ordinal + shift).mod(7)] }
                } else {
                    recurrence.days
                },
            until = recurrence.until?.plus(shift, DateTimeUnit.DAY),
        )
    return withStart(date, time).copy(recurrence = movedRule)
}

/** A weekly series with no day picked starts on the day of the event. */
fun CalendarEvent.withFrequency(frequency: Frequency): CalendarEvent {
    val days =
        if (frequency == Frequency.WEEKLY &&
            recurrence.days.isEmpty()
        ) {
            setOf(startDate.dayOfWeek)
        } else {
            recurrence.days
        }
    return copy(
        recurrence =
            recurrence.copy(
                frequency = frequency,
                days = days,
                weekdayOrdinal = if (frequency == Frequency.MONTHLY) recurrence.weekdayOrdinal else null,
                bySetPosition = if (frequency == Frequency.MONTHLY) recurrence.bySetPosition else null,
            ),
    )
}
