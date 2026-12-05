package it.matteopinna.myroutines.feature.calendar.data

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
import kotlinx.serialization.Serializable

internal fun LocalTime.minuteOfDay(): Long = (hour * 60 + minute).toLong()

private fun Long.toTime(): LocalTime = LocalTime((this / 60).toInt().coerceIn(0, 23), (this % 60).toInt())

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

internal fun Calendar_event.toPayload() =
    CalendarEventPayload(
        id,
        title,
        notes,
        location,
        kind,
        start_date,
        start_minute,
        end_date,
        end_minute,
        time_zone,
        color,
        task_id,
        recurrence,
        repeat_interval,
        repeat_days,
        repeat_until,
        excluded_dates,
        created_at,
        updated_at,
        deleted_at,
        version,
        origin,
        goal_id,
        presence,
    )

/** Versioned sync DTO (spec §15). */
@Serializable
internal data class CalendarEventPayload(
    val id: String,
    val title: String,
    val notes: String,
    val location: String,
    val kind: String,
    val startDate: String,
    val startMinute: Long?,
    val endDate: String,
    val endMinute: Long?,
    val timeZone: String,
    val color: Long,
    val taskId: String?,
    val recurrence: String,
    val repeatInterval: Long,
    val repeatDays: Long,
    val repeatUntil: String?,
    val excludedDates: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val origin: String,
    val goalId: String?,
    val presence: String,
)
