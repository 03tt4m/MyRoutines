package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlin.time.Clock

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
        val incoming = remote.localFields(remote.timeZone ?: imported.source_time_zone, source.title, zones)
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

    private companion object {
        const val CALENDAR_EVENT_PAYLOAD_VERSION = 3L
    }
}
