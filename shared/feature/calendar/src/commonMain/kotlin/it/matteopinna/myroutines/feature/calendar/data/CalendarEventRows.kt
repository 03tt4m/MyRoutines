package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.time.HOURS_PER_DAY
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Calendar_event
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.daysFromBits
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

private fun Long.toTime(): LocalTime =
    LocalTime(
        (this / MINUTES_PER_HOUR).toInt().coerceIn(0, HOURS_PER_DAY - 1),
        (this % MINUTES_PER_HOUR).toInt(),
    )

internal fun Calendar_event.toDomain(zones: ZoneProvider): CalendarEvent =
    CalendarEvent(
        id = id,
        title = title,
        startDate = LocalDate.parse(start_date),
        startTime = start_minute?.toTime(),
        endDate = LocalDate.parse(end_date),
        endTime = end_minute?.toTime(),
        kind = EventKind.fromStorage(kind),
        timeZone = zoneOrDefault(time_zone, zones),
        notes = notes,
        location = location,
        color = color.toInt(),
        taskId = task_id,
        recurrence =
            Recurrence(
                frequency = Frequency.fromStorage(recurrence),
                interval = repeat_interval.toInt(),
                days = daysFromBits(repeat_days.toInt()),
                until = repeat_until?.let(LocalDate::parse),
            ),
        excludedDates =
            excluded_dates
                .split(',')
                .filter { it.isNotBlank() }
                .mapTo(mutableSetOf()) { LocalDate.parse(it) },
        origin = EventOrigin.fromStorage(origin),
        goalId = goal_id,
        presence = Presence.fromStorage(presence),
    )

/** A zone id from another device may be unknown here; the event then follows the local zone. */
private fun zoneOrDefault(
    id: String,
    zones: ZoneProvider,
): TimeZone =
    try {
        TimeZone.of(id)
    } catch (_: IllegalArgumentException) {
        zones.current()
    }
