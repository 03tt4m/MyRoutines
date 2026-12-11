package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopy
import it.matteopinna.myroutines.database.task.TaskSync
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Deleting on Google the copy of a task takes the task off the plan: no day and no time, not deleted (ADR 0057).
 * Only the copying device acts: it is the one that removes copies itself, so its links are up to date.
 */
internal class TaskCopyDeletions(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val presence: CopyPresence,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val api: GoogleCalendarApi,
) {
    private val tasks = TaskSync(database, outbox, clock)

    /** Reads the raw events of an incremental download of [calendarId]. */
    suspend fun apply(calendarId: String, events: List<JsonObject>) {
        val cancelled = events.filter { it.string("status") == "cancelled" }
        val storedSeries = database.segments()
        val masters = mutableMapOf<String, JsonObject?>()
        cancelled.forEach { unplanOccurrence(calendarId, it, storedSeries, masters) }
        val gone = cancelled.mapNotNull { it.string("id") }.toSet()
        if (gone.isEmpty()) return
        val copier = presence.isCopier(clock.now().toEpochMilliseconds())
        database.transaction {
            database.googleCopyQueries
                .selectLiveCopies()
                .executeAsList()
                .filter { it.id.startsWith(TASK_COPY_PREFIX) && it.calendar_id == calendarId }
                // Its own event was removed by the app, when the series took its place.
                .filterNot { it.content_hash.startsWith(SERIES_MARK) }
                .forEach { copy ->
                    val taskId = copy.id.removePrefix(TASK_COPY_PREFIX)
                    val task = database.taskQueries.selectById(taskId).executeAsOneOrNull()
                    // A converted commitment is removed by the user only: any device may take note.
                    val origin = task?.origin_event?.let(ProjectCalendarEventReference::decode)?.eventId
                    val eventId = origin ?: EventCopies.googleId(taskId).takeIf { copier }
                    if (eventId !in gone) return@forEach
                    database.googleCopyQueries.markCopyDeleted(clock.now().toEpochMilliseconds(), copy.id)
                    outbox.recordGoogleCopy(database.googleCopyQueries.selectCopy(copy.id).executeAsOne())
                    if (origin != null) {
                        database.taskQueries.setOrigin(null, clock.now().toEpochMilliseconds(), taskId)
                    }
                    if (task != null) tasks.setPlannedDate(taskId, null)
                }
        }
    }

    /** A cancelled expanded instance is an exception on Google; unplan only its matching local occurrence. */
    private suspend fun unplanOccurrence(
        calendarId: String,
        event: JsonObject,
        storedSeries: Map<String, List<Segment>>,
        masters: MutableMap<String, JsonObject?>,
    ) {
        val masterId = event.string("recurringEventId") ?: return
        val eventDate = event.originalDate(zones) ?: return
        val series = seriesOf(calendarId, eventDate, masterId, storedSeries) ?: return
        val master =
            if (masterId in
                masters
            ) {
                masters[masterId]
            } else {
                api.event(calendarId, masterId).also { masters[masterId] = it }
            }
        val cut = master?.let { it.wasCutBefore(eventDate, series.second, zones) } == true
        database.transaction {
            val occurrences = database.taskQueries.selectOccurrences(series.first).executeAsList()
            if (cut) {
                val now = clock.now().toEpochMilliseconds()
                occurrences
                    .filter {
                        it.occurrence_date.orEmpty() >= eventDate.toString() &&
                            it.deleted_at == null && it.state !in CLOSED_STATES
                    }.forEach { occurrence ->
                        database.taskQueries.setRecurrence(
                            recurrenceId = null,
                            occurrenceDate = null,
                            dueDate = occurrence.due_date,
                            updatedAt = now,
                            id = occurrence.id,
                        )
                        tasks.setPlannedDate(occurrence.id, null)
                    }
                endSeries(series.first, now)
            } else {
                occurrences
                    .firstOrNull { it.occurrence_date == eventDate.toString() }
                    ?.let { tasks.setPlannedDate(it.id, null) }
            }
        }
    }

    private fun seriesOf(
        calendarId: String,
        date: LocalDate,
        masterId: String,
        storedSeries: Map<String, List<Segment>>,
    ): Pair<String, Segment>? =
        storedSeries
            .flatMap { (recurrenceId, segments) ->
                segments
                    .filter { it.calendar == calendarId && it.covers(date) }
                    .map { recurrenceId to it }
            }.firstOrNull { (_, segment) -> SeriesEvents.googleId(segment.key) == masterId }

    private fun JsonObject.originalDate(zones: ZoneProvider): LocalDate? {
        val original = this["originalStartTime"] as? JsonObject ?: return null
        original.string("date")?.let { return runCatching { LocalDate.parse(it) }.getOrNull() }
        val value = original.string("dateTime") ?: return null
        val zone =
            original.string("timeZone")?.let { runCatching { kotlinx.datetime.TimeZone.of(it) }.getOrNull() }
                ?: zones.current()
        return runCatching { Instant.parse(value).toLocalDateTime(zone).date }.getOrNull()
    }

    private fun endSeries(id: String, now: Long) {
        val query = database.taskRecurrenceQueries
        query.setEnded(endedAt = now, updatedAt = now, id = id)
        val row = query.selectById(id).executeAsOne()
        val payload =
            buildJsonObject {
                put("id", row.id)
                put("frequency", row.frequency)
                put("interval", row.interval)
                put("days", row.days)
                put("anchor", row.anchor)
                put("startDate", row.start_date)
                row.next_date?.let { put("nextDate", it) }
                row.until_date?.let { put("untilDate", it) }
                row.max_count?.let { put("maxCount", it) }
                put("generated", row.generated)
                put("horizonDays", row.horizon_days)
                put("missed", row.missed)
                row.keep_days?.let { put("keepDays", it) }
                row.ended_at?.let { put("endedAt", it) }
                put("createdAt", row.created_at)
                put("updatedAt", row.updated_at)
                row.deleted_at?.let { put("deletedAt", it) }
                put("version", row.version)
            }
        outbox.record(
            "task_recurrence",
            id,
            row.version,
            SyncOperation.UPSERT,
            payload.toString(),
            RECURRENCE_PAYLOAD_VERSION,
        )
    }

    private fun JsonObject.wasCutBefore(date: LocalDate, segment: Segment, zones: ZoneProvider): Boolean {
        val rule = recurrenceLines().firstOrNull { it.startsWith("RRULE:") } ?: return false
        val until = rule.substringAfter("UNTIL=", "").substringBefore(';').takeIf { it.isNotBlank() } ?: return false
        val compact = until.substringBefore('T')
        val untilDate =
            if ('T' in until) {
                val zone =
                    (this["start"] as? JsonObject)
                        ?.string("timeZone")
                        ?.let { runCatching { kotlinx.datetime.TimeZone.of(it) }.getOrNull() }
                        ?: zones.current()
                val instant = until.asUtcInstant() ?: return false
                instant.toLocalDateTime(zone).date
            } else {
                runCatching {
                    LocalDate(
                        compact.substring(0, 4).toInt(),
                        compact.substring(4, 6).toInt(),
                        compact.substring(6, 8).toInt(),
                    )
                }.getOrNull() ?: return false
            }
        return untilDate < date && (segment.until.isEmpty() || untilDate.toString() < segment.until)
    }

    private fun String.asUtcInstant(): Instant? {
        if (length != UTC_RULE_DATE_TIME_LENGTH || this[RULE_DATE_LENGTH] != 'T' || last() != 'Z') return null
        val iso = "${substring(
            0,
            4,
        )}-${substring(4, 6)}-${substring(6, 8)}T${substring(9, 11)}:${substring(11, 13)}:${substring(13, 15)}Z"
        return runCatching { Instant.parse(iso) }.getOrNull()
    }

    private companion object {
        const val RULE_DATE_LENGTH = 8
        const val UTC_RULE_DATE_TIME_LENGTH = 16
        const val RECURRENCE_PAYLOAD_VERSION = 9L
        val CLOSED_STATES = setOf("COMPLETED", "CANCELLED", "ARCHIVED")
    }
}
