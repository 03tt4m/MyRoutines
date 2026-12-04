package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Calendar_event
import it.matteopinna.myroutines.database.Google_event_import
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class GoogleImportedOccurrence(
    val googleId: String,
    val title: String,
    val notes: String,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val startDate: String?,
    val endDate: String?,
    val timeZone: String?,
)

/** Reconciles explicitly imported Google occurrences with their internal, synced calendar-event copies. */
class GoogleEventImportSync(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val imports get() = database.googleCalendarQueries
    private val events get() = database.calendarEventQueries

    /** Called from the Google download transaction after an occurrence changes. */
    fun applyRemote(calendarGoogleId: String, remote: GoogleImportedOccurrence) {
        val imported =
            imports
                .selectGoogleEventImportBySource(calendarGoogleId, remote.googleId)
                .executeAsOneOrNull() ?: return
        val event = events.selectById(imported.calendar_event_id).executeAsOneOrNull()
        if (event == null || event.deleted_at != null) {
            imports.deleteGoogleEventImport(imported.id)
            return
        }

        val source = imported.sourceFields()
        val incoming = remote.localFields(remote.timeZone ?: imported.source_time_zone, source.title)
        if (incoming == source) {
            if (imported.conflict_title != null) updateSource(imported.id, incoming)
            return
        }

        if (event.importFields() == source) {
            applyToEvent(event.id, incoming)
            updateSource(imported.id, incoming)
        } else {
            setConflict(imported.id, incoming)
        }
    }

    /** Accepts the latest Google version from the conflict card and keeps tracking the source. */
    fun useGoogleVersion(eventId: String) {
        database.transaction {
            val imported = imports.selectGoogleEventImportByEvent(eventId).executeAsOneOrNull() ?: return@transaction
            val title = imported.conflict_title ?: return@transaction
            val incoming = imported.conflictFields(title)
            val event = events.selectById(eventId).executeAsOneOrNull()
            if (event == null || event.deleted_at != null) {
                imports.deleteGoogleEventImport(imported.id)
                return@transaction
            }
            applyToEvent(eventId, incoming)
            updateSource(imported.id, incoming)
        }
    }

    /** Keeps the internal version and turns it into an ordinary independent event. */
    fun keepAppVersion(eventId: String) {
        database.transaction {
            imports
                .selectGoogleEventImportByEvent(eventId)
                .executeAsOneOrNull()
                ?.let { imports.deleteGoogleEventImport(it.id) }
        }
    }

    private fun applyToEvent(id: String, fields: ImportedFields) {
        events.updateFromGoogleImport(
            title = fields.title,
            notes = fields.notes,
            location = fields.location,
            start_date = fields.startDate,
            start_minute = fields.startMinute,
            end_date = fields.endDate,
            end_minute = fields.endMinute,
            time_zone = fields.timeZone,
            updated_at = now(),
            id = id,
        )
        val event = events.selectById(id).executeAsOne()
        outbox.record(
            entityType = "calendar_event",
            entityId = event.id,
            entityVersion = event.version,
            operation = SyncOperation.UPSERT,
            payload = """{"id":"${event.id}"}""",
            payloadVersion = CALENDAR_EVENT_PAYLOAD_VERSION,
        )
    }

    private fun GoogleImportedOccurrence.localFields(timeZoneId: String, fallbackTitle: String): ImportedFields {
        val zone = runCatching { TimeZone.of(timeZoneId) }.getOrElse { zones.current() }
        val startDateText = startDate
        if (startDateText != null) {
            val start = LocalDate.parse(startDateText)
            val exclusiveEnd = endDate?.let(LocalDate::parse) ?: start.plus(1, DateTimeUnit.DAY)
            return ImportedFields(
                title = title.ifBlank { fallbackTitle },
                notes = notes,
                location = location,
                startDate = start.toString(),
                startMinute = null,
                endDate = maxOf(start, exclusiveEnd.minus(1, DateTimeUnit.DAY)).toString(),
                endMinute = null,
                timeZone = timeZoneId,
            )
        }
        val start = Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone)
        val end = Instant.fromEpochMilliseconds(endAt).toLocalDateTime(zone)
        return ImportedFields(
            title = title.ifBlank { fallbackTitle },
            notes = notes,
            location = location,
            startDate = start.date.toString(),
            startMinute = start.time.minuteOfDay(),
            endDate = end.date.toString(),
            endMinute = end.time.minuteOfDay(),
            timeZone = timeZoneId,
        )
    }

    private fun Google_event_import.sourceFields() =
        ImportedFields(
            source_title,
            source_notes,
            source_location,
            source_start_date,
            source_start_minute,
            source_end_date,
            source_end_minute,
            source_time_zone,
        )

    private fun Google_event_import.conflictFields(title: String) =
        ImportedFields(
            title,
            conflict_notes.orEmpty(),
            conflict_location.orEmpty(),
            conflict_start_date ?: source_start_date,
            conflict_start_minute,
            conflict_end_date ?: source_end_date,
            conflict_end_minute,
            conflict_time_zone ?: source_time_zone,
        )

    private fun Calendar_event.importFields() =
        ImportedFields(title, notes, location, start_date, start_minute, end_date, end_minute, time_zone)

    private fun updateSource(id: String, fields: ImportedFields) {
        imports.updateGoogleEventImportSource(
            source_title = fields.title,
            source_notes = fields.notes,
            source_location = fields.location,
            source_start_date = fields.startDate,
            source_start_minute = fields.startMinute,
            source_end_date = fields.endDate,
            source_end_minute = fields.endMinute,
            source_time_zone = fields.timeZone,
            updated_at = now(),
            id = id,
        )
    }

    private fun setConflict(id: String, fields: ImportedFields) {
        imports.setGoogleEventImportConflict(
            conflict_title = fields.title,
            conflict_notes = fields.notes,
            conflict_location = fields.location,
            conflict_start_date = fields.startDate,
            conflict_start_minute = fields.startMinute,
            conflict_end_date = fields.endDate,
            conflict_end_minute = fields.endMinute,
            conflict_time_zone = fields.timeZone,
            updated_at = now(),
            id = id,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private data class ImportedFields(
        val title: String,
        val notes: String,
        val location: String,
        val startDate: String,
        val startMinute: Long?,
        val endDate: String,
        val endMinute: Long?,
        val timeZone: String,
    )

    private companion object {
        const val CALENDAR_EVENT_PAYLOAD_VERSION = 3L
    }
}

private fun kotlinx.datetime.LocalTime.minuteOfDay(): Long = (hour * 60 + minute).toLong()

internal fun RemoteEvent.toImportedOccurrence() =
    GoogleImportedOccurrence(googleId, title, notes, location, startAt, endAt, startDate, endDate, timeZone)
