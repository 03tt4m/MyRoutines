package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlin.time.Clock

/** The links between internal items and their copies on Google, written with their outbox entry. */
internal class CopyLinks(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val outbox: SyncOutbox,
    private val clock: Clock,
) {
    private val queries get() = database.googleCopyQueries

    /** A copy in a calendar this device cannot reach is forgotten: the user can remove it from Google. */
    suspend fun remove(eventId: String, calendar: String, writable: Set<String>) {
        if (calendar in writable) api.delete(calendar, googleIdForCopy(eventId), notifyGuests = false)
        database.transaction {
            queries.markCopyDeleted(clock.now().toEpochMilliseconds(), eventId)
            recordCopy(eventId)
        }
    }

    fun save(eventId: String, calendar: String, hash: String) {
        database.transaction {
            queries.upsertCopy(eventId, calendar, hash, clock.now().toEpochMilliseconds())
            recordCopy(eventId)
        }
    }

    private fun recordCopy(id: String) {
        val row = queries.selectCopy(id).executeAsOne()
        outbox.record(
            "google_copy",
            id,
            row.version,
            if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE,
            """{"id":"$id"}""",
        )
    }

    private fun googleIdForCopy(id: String): String =
        if (id.startsWith(ROUTINE_COPY_PREFIX)) {
            EventCopies.googleId(id.removePrefix(ROUTINE_COPY_PREFIX))
        } else {
            EventCopies.googleId(id)
        }
}
