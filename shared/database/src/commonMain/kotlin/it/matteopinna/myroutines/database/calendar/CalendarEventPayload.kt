package it.matteopinna.myroutines.database.calendar

import it.matteopinna.myroutines.database.Calendar_event
import kotlinx.serialization.Serializable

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
