package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordCalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.toBits

/** The rows of the internal events and their sync records. Writes run inside the caller's transaction. */
internal class EventRows(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
) {
    val events = database.calendarEventQueries

    /**
     * Inserts (blank or unknown id) or updates, and queues the change for sync. A new row takes [idIfNew] when
     * given, a fresh id otherwise. Returns the id.
     */
    fun put(event: CalendarEvent, now: Long, idIfNew: String? = null): String {
        val existing = event.id.takeIf { it.isNotBlank() }?.let { events.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: idIfNew ?: ids.newId()
        val title = event.title.trim()
        val recurrence = event.recurrence
        val days = if (recurrence.frequency == Frequency.WEEKLY) recurrence.days.toBits().toLong() else 0L
        val excluded = event.excludedDates.sorted().joinToString(",")
        if (existing == null) {
            events.insert(
                id = id,
                title = title,
                notes = event.notes,
                location = event.location.trim(),
                kind = event.kind.name,
                start_date = event.startDate.toString(),
                start_minute = event.startTime?.minuteOfDay()?.toLong(),
                end_date = event.endDate.toString(),
                end_minute = event.endTime?.minuteOfDay()?.toLong(),
                time_zone = event.timeZone.id,
                color = event.color.toLong(),
                task_id = event.taskId,
                recurrence = recurrence.frequency.name,
                repeat_interval = recurrence.interval.toLong(),
                repeat_days = days,
                repeat_until = recurrence.until?.toString(),
                excluded_dates = excluded,
                created_at = now,
                updated_at = now,
                origin = event.origin.name,
                goal_id = event.goalId,
                presence = event.presence.name,
            )
        } else {
            events.update(
                title = title,
                notes = event.notes,
                location = event.location.trim(),
                kind = event.kind.name,
                startDate = event.startDate.toString(),
                startMinute = event.startTime?.minuteOfDay()?.toLong(),
                endDate = event.endDate.toString(),
                endMinute = event.endTime?.minuteOfDay()?.toLong(),
                timeZone = event.timeZone.id,
                color = event.color.toLong(),
                taskId = event.taskId,
                recurrence = recurrence.frequency.name,
                repeatInterval = recurrence.interval.toLong(),
                repeatDays = days,
                repeatUntil = recurrence.until?.toString(),
                excludedDates = excluded,
                origin = event.origin.name,
                goalId = event.goalId,
                presence = event.presence.name,
                updatedAt = now,
                id = id,
            )
        }
        record(id)
        return id
    }

    fun record(id: String) = outbox.recordCalendarEvent(events.selectById(id).executeAsOne())
}
