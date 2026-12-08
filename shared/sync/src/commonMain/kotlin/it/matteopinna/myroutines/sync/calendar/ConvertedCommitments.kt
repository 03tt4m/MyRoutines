package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Google_event
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task
import it.matteopinna.myroutines.database.calendar.recordGoogleCopy
import it.matteopinna.myroutines.database.task.TaskSync
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlin.time.Clock

private const val MINUTES_PER_HOUR = 60
private const val MS_PER_MINUTE = 60_000L
private const val QUICK_MINUTES = 5L
private const val NORMAL_MINUTES = 15L

/**
 * The events of commitments turned into tasks (ADR 0046) follow their task: moved with it, removed when it loses
 * its time or is deleted. The change goes through the same local edit and push as one made in the Calendar.
 * What was last sent is kept in the synced google_copy link, so a device with an older task changes nothing.
 */
internal class ConvertedCommitments(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val events get() = database.googleCalendarQueries
    private val links get() = database.googleCopyQueries
    private val tasks = TaskSync(database, outbox, clock)

    fun apply() {
        database.transaction {
            database.taskQueries.selectWithOrigin().executeAsList().forEach { id ->
                database.taskQueries
                    .selectById(id)
                    .executeAsOneOrNull()
                    ?.let(::follow)
            }
        }
    }

    private fun follow(task: Task) {
        val reference = task.origin_event?.let(ProjectCalendarEventReference::decode) ?: return
        val calendar = writableCalendar(reference.calendarId ?: return) ?: return
        val event = events.selectByGoogleId(calendar.id, reference.eventId).executeAsOneOrNull() ?: return
        // Guests added later on Google: a change would write to them without the user's confirmation.
        if (event.guests > 0) return
        val day = task.planned_date
        val minute = task.planned_minute?.toInt()
        if (task.deleted_at != null || day == null || minute == null) {
            remove(task, event)
        } else {
            move(task, event, calendar.google_id, LocalDate.parse(day), minute)
        }
    }

    private fun writableCalendar(googleId: String) =
        events
            .selectCalendars()
            .executeAsList()
            .firstOrNull { it.google_id == googleId }
            ?.takeIf { it.writable == 1L && it.access_role in GooglePush.PUSH_ROLES }

    private fun remove(task: Task, event: Google_event) {
        val now = clock.now().toEpochMilliseconds()
        val key = TASK_COPY_PREFIX + task.id
        events.setPending(pending = GoogleCalendarSync.PENDING_DELETE, updated_at = now, id = event.id)
        links.markCopyDeleted(now, key)
        links.selectCopy(key).executeAsOneOrNull()?.let(outbox::recordGoogleCopy)
        // From now on it is an ordinary task: scheduled again, it gets a copy of its own.
        database.taskQueries.setOrigin(originEvent = null, updatedAt = now, id = task.id)
        tasks.record(task.id)
    }

    private fun move(task: Task, event: Google_event, calendarId: String, day: LocalDate, minute: Int) {
        val now = clock.now().toEpochMilliseconds()
        val key = TASK_COPY_PREFIX + task.id
        val start =
            LocalDateTime(day, LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR))
                .toInstant(zones.current())
                .toEpochMilliseconds()
        val usual = if (task.size == "QUICK") QUICK_MINUTES else NORMAL_MINUTES
        val length = task.estimate_minutes ?: task.estimate_min_minutes
        // A task without a duration keeps the length the commitment had.
        val end = start + (length?.let { it * MS_PER_MINUTE } ?: keptLength(event.start_at, event.end_at, usual))
        val sent = "${task.title}|${task.notes}|$start|$end"
        val link = links.selectCopy(key).executeAsOneOrNull()?.takeIf { it.deleted_at == null }
        if (link?.content_hash == sent) return
        val same =
            event.title == task.title && event.notes == task.notes && event.start_at == start && event.end_at == end
        if (!same) {
            events.updateLocal(
                title = task.title,
                notes = task.notes,
                location = event.location,
                start_at = start,
                end_at = end,
                start_date = null,
                end_date = null,
                time_zone = event.time_zone ?: zones.current().id,
                pending = GoogleCalendarSync.PENDING_UPDATE,
                updated_at = now,
                id = event.id,
            )
        }
        links.upsertCopy(key, calendarId, sent, now)
        outbox.recordGoogleCopy(links.selectCopy(key).executeAsOne())
    }

    private fun keptLength(start: Long, end: Long, usualMinutes: Long): Long =
        (end - start).takeIf { it > 0 } ?: (usualMinutes * MS_PER_MINUTE)
}
