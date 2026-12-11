package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopy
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
        // An occurrence of a recurring event has no event of its own to delete.
        val own =
            queries
                .selectCopy(eventId)
                .executeAsOneOrNull()
                ?.content_hash
                ?.startsWith(SERIES_MARK) != true
        if (own && calendar in writable) api.delete(calendar, googleIdForCopy(eventId), notifyGuests = false)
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

    private fun recordCopy(id: String) = outbox.recordGoogleCopy(queries.selectCopy(id).executeAsOne())

    private fun googleIdForCopy(id: String): String =
        if (id.startsWith(SERIES_COPY_PREFIX)) {
            SeriesEvents.googleId(id)
        } else {
            EventCopies.googleId(id.removePrefix(ROUTINE_COPY_PREFIX).removePrefix(TASK_COPY_PREFIX))
        }
}
