package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/**
 * The days that hold a calendar commitment, the signal of `RuleCondition.CalendarEventOn` (ADR 0012).
 * Counts every day an internal event touches, occurrences of a series included, and every Google event
 * shown in the calendar. Blocks the Planner placed itself are left out: they come from the plan, so a rule
 * reading them could trigger the Planner on its own output.
 */
object EventDays {
    fun of(
        internal: List<CalendarEvent>,
        google: List<CalendarItem>,
        from: LocalDate,
        to: LocalDate,
    ): Set<LocalDate> {
        if (to < from) return emptySet()
        val days = mutableSetOf<LocalDate>()
        internal
            .filter { it.origin == EventOrigin.USER }
            .forEach { event ->
                event.occurrenceStarts(from, to).forEach { start ->
                    var day = start
                    repeat(event.spanDays + 1) {
                        if (day in from..to) days += day
                        day = day.plus(1, DateTimeUnit.DAY)
                    }
                }
            }
        if (google.isNotEmpty()) {
            var day = from
            while (day <= to) {
                if (google.any { it.touches(day) }) days += day
                day = day.plus(1, DateTimeUnit.DAY)
            }
        }
        return days
    }

    fun observe(
        events: EventRepository,
        google: GoogleEventRepository,
        from: LocalDate,
        to: LocalDate,
        zone: TimeZone,
    ): Flow<Set<LocalDate>> =
        combine(events.observeBetween(from, to), google.observeItems(from, to, zone)) { internal, external ->
            of(internal, external, from, to)
        }
}
