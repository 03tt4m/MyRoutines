package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Google_trash
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.calendar.NewEventIds.withId
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val HTTP_BAD_REQUEST = 400
private const val HTTP_FORBIDDEN = 403

/**
 * Commitments restored from the Trash (ADR 0046). Google lets a cancelled event be confirmed again for a time it
 * does not state; once it is gone the event is created anew, without guests and without the link to a project.
 * Without network the request stays and is tried at the next pass.
 */
internal class RestoredCommitments(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val zones: ZoneProvider,
) {
    private val queries get() = database.googleTrashQueries

    suspend fun run() {
        queries.selectToRestore().executeAsList().forEach { row ->
            try {
                restore(row)
                queries.delete(row.id)
            } catch (error: CloudException.Server) {
                // Google refuses (no permission any more): back to the Trash, not asked again at every pass.
                if (error.status != HTTP_BAD_REQUEST && error.status != HTTP_FORBIDDEN) throw error
                queries.cancelRestore(row.id)
            }
        }
    }

    private suspend fun restore(row: Google_trash) {
        val confirmed = buildJsonObject { put("status", "confirmed") }
        val revived = api.patch(row.calendar_google_id, row.google_id, null, confirmed, row.guests > 0)
        if (revived == null) {
            val newId = NewEventIds.forRow(row.id)
            api.upsert(row.calendar_google_id, newId, row.fields().toGoogleBody(zones).withId(newId))
        }
        database.googleCalendarQueries
            .selectCalendars()
            .executeAsList()
            .firstOrNull { it.google_id == row.calendar_google_id }
            ?.let { database.googleCalendarQueries.resetSyncState(it.id) }
    }

    private fun Google_trash.fields() =
        LocalEventFields(title, notes, location, start_at, end_at, start_date, end_date, time_zone)
}
