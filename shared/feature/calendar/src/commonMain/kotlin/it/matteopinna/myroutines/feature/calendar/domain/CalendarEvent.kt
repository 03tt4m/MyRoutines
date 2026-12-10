package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil

/**
 * An event of the internal calendar. Times are wall-clock in [timeZone], the zone where it was created,
 * so a series at 9:00 stays at 9:00 across daylight saving time. All-day events have no times and keep
 * their days in any zone.
 */
data class CalendarEvent(
    val id: String,
    val title: String,
    val startDate: LocalDate,
    val startTime: LocalTime? = null,
    val endDate: LocalDate = startDate,
    val endTime: LocalTime? = null,
    val kind: EventKind = EventKind.EVENT,
    val timeZone: TimeZone,
    val notes: String = "",
    val location: String = "",
    val color: Int = 0,
    /** The custom label of a Google event; "" to take it off (ADR 0047). Unused by the app's own events. */
    val labelId: String? = null,
    val taskId: String? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    val excludedDates: Set<LocalDate> = emptySet(),
    val origin: EventOrigin = EventOrigin.USER,
    /** A block reserved for this goal (step 9d): time logged from it counts for the goal. */
    val goalId: String? = null,
    /** Whether the user takes part in this event: PRESENT, ABSENT, or UNSURE. Default PRESENT. */
    val presence: Presence = Presence.PRESENT,
) {
    val allDay: Boolean get() = startTime == null

    /** Whether the event touches the user's time (PRESENT or UNSURE). */
    val countsAsAttending: Boolean get() = presence != Presence.ABSENT

    /** Days between the start and the end of one occurrence. */
    val spanDays: Int get() = startDate.daysUntil(endDate)

    fun validate(): AppError.Validation? = problem()

    /** Start days of the occurrences that touch any day from [from] to [to], in the event's own zone. */
    fun occurrenceStarts(from: LocalDate, to: LocalDate): List<LocalDate> = startsBetween(from, to)
}
