package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGooglePending
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * "This and following events": the series is cut at the occurrence, as Google documents it. A new series with the
 * wanted version starts there, the old one ends just before. The new series has an id derived from the event and
 * the occurrence where it is cut, not from the time of the change: a pass interrupted half way, even after a
 * further edit, is repeated on the same new series instead of making a second one (ADR 0008, E-A2-2).
 */
internal class GoogleSeriesSplit(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val zones: ZoneProvider,
    private val series: GoogleSeriesPush,
) {
    private val queries get() = database.googleCalendarQueries

    /** The new series (or the patched one when the cut is at its first occurrence); null when Google lost it. */
    suspend fun patch(row: SelectGooglePending, seriesId: String, notify: Boolean): JsonObject? {
        val calendar = row.calendar_google_id
        val newId = row.followingId()
        val created = api.event(calendar, newId)?.takeUnless { it.isCancelled() }
        val instance = row.google_id?.let { api.event(calendar, it) }?.takeUnless { it.isCancelled() }
        // An occurrence that is gone while the new series exists was cut away by an earlier, interrupted pass.
        if (instance == null) return created?.also { queries.resetSyncState(row.calendar_id) }
        val master = api.event(calendar, seriesId) ?: return null
        val cut = SeriesCut.of(master, instance, zones.zoneOf(master, row.time_zone)) ?: return null
        if (created != null && master.recurrenceLines().endBefore(cut)) {
            queries.resetSyncState(row.calendar_id)
            return created
        }
        if (cut.at <= cut.seriesStart) return series.patch(row, seriesId, notify)
        val instances = api.instances(calendar, seriesId, cut.at + CANCELLED_HORIZON)
        val body = followingSeries(newId, row, master, instance, cut, instances) ?: return null
        val inserted = api.upsert(calendar, newId, body, notify)
        if (!trim(row, master, cut, notify)) return null
        queries.resetSyncState(row.calendar_id)
        return inserted
    }

    /** Ends the old series before the cut. When Google refuses, the new series is taken back. */
    private suspend fun trim(row: SelectGooglePending, master: JsonObject, cut: SeriesCut, notify: Boolean): Boolean {
        val lines = master.recurrenceLines().endingBefore(cut)
        val body = buildJsonObject { put("recurrence", JsonArray(lines.map(::JsonPrimitive))) }
        val seriesId = master.string("id") ?: return false
        val patched =
            try {
                api.patch(row.calendar_google_id, seriesId, master.string("etag"), body, notify)
            } catch (error: EventChanged) {
                takeBack(row, notify)
                throw error
            } catch (error: CloudException.Server) {
                if (error.status in CLIENT_ERRORS) takeBack(row, notify)
                throw error
            }
        if (patched == null) takeBack(row, notify)
        return patched != null
    }

    private suspend fun takeBack(row: SelectGooglePending, notify: Boolean) =
        api.delete(row.calendar_google_id, row.followingId(), notify)

    /** Google ids use the letters a to v and digits. */
    private fun SelectGooglePending.followingId(): String =
        googleIdPart(id) + "f" + googleIdPart(google_id ?: updated_at.toString())

    private fun googleIdPart(text: String): String = text.lowercase().filter { it in '0'..'9' || it in 'a'..'v' }
}

internal fun JsonObject.isCancelled(): Boolean = string("status") == "cancelled"
