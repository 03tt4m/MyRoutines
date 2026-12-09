package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

private const val DEFAULT_START_HOUR = 9

/** The event the editor opens on: a new one, possibly from an Inbox suggestion, or the tapped occurrence. */
internal class EventDrafts(
    private val today: LocalDate,
    private val zones: ZoneProvider,
    private val prefill: InboxDraft?,
) {
    fun new(newStart: String): CalendarEvent {
        val slot = NewSlot.parse(newStart)
        return newEvent(slot?.start ?: prefill?.start(), slot?.end)
    }

    private fun newEvent(start: LocalDateTime?, until: LocalDateTime?): CalendarEvent {
        val zone = zones.current()
        val begin = start ?: LocalDateTime(today, LocalTime(DEFAULT_START_HOUR, 0))
        val end = until ?: begin.toInstant(zone).plus(1.hours).toLocalDateTime(zone)
        return CalendarEvent(
            id = "",
            title = prefill?.title.orEmpty(),
            notes = prefill?.notes.orEmpty(),
            startDate = begin.date,
            startTime = begin.time,
            endDate = end.date,
            endTime = end.time,
            timeZone = zone,
        )
    }

    /** The recognised day and time of a suggestion; a missing half takes the default of a new event. */
    private fun InboxDraft.start(): LocalDateTime? {
        if (date == null && time == null) return null
        return LocalDateTime(date ?: today, time ?: LocalTime(DEFAULT_START_HOUR, 0))
    }

    /** Shows a series at the tapped occurrence, keeping its length. */
    fun CalendarEvent.atOccurrence(day: LocalDate?): CalendarEvent {
        if (day == null || day == startDate) return this
        return copy(startDate = day, endDate = day.plus(spanDays, DateTimeUnit.DAY))
    }
}
