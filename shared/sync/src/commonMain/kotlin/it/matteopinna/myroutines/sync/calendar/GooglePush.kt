package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGooglePending
import it.matteopinna.myroutines.sync.calendar.NewEventIds.withId
import it.matteopinna.myroutines.sync.remote.CloudException

private enum class PushResult { DONE, CONFLICT }

/** Local changes up to Google, one pending row at a time; what Google will not take is kept aside. */
internal class GooglePush(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val zones: ZoneProvider,
    private val cache: GoogleEventCache,
    private val series: GoogleSeriesPush,
    private val split: GoogleSeriesSplit,
) {
    private val queries get() = database.googleCalendarQueries

    suspend fun run(): Pair<Int, Int> {
        var uploaded = 0
        var conflicts = 0
        queries
            .selectGooglePending()
            .executeAsList()
            .filter { it.writable == 1L && it.access_role in PUSH_ROLES }
            .forEach { row ->
                when (pushOne(row)) {
                    PushResult.DONE -> uploaded++
                    PushResult.CONFLICT -> conflicts++
                }
            }
        return uploaded to conflicts
    }

    private suspend fun pushOne(row: SelectGooglePending): PushResult =
        when (row.pending) {
            GoogleCalendarSync.PENDING_CREATE -> create(row)
            GoogleCalendarSync.PENDING_DELETE -> delete(row)
            else -> update(row)
        }

    private suspend fun create(row: SelectGooglePending): PushResult {
        val notify = row.guests > 0
        val newId = row.google_id ?: NewEventIds.forRow(row.id)
        val body = row.fields().toGoogleBody(zones).withId(newId)
        val created = api.upsert(row.calendar_google_id, newId, body, notify)
        val event = created.toRemoteEvent()
        val googleId = event?.googleId ?: created.string("id")
        // A download may have brought the event back before the answer was known: it is this same event.
        googleId
            ?.let { queries.selectByGoogleId(row.calendar_id, it).executeAsOneOrNull() }
            ?.takeIf { it.id != row.id }
            ?.let { queries.deleteEvent(it.id) }
        queries.markPushed(
            googleId,
            event?.etag,
            event?.link,
            row.updated_at,
            row.id,
        )
        return PushResult.DONE
    }

    private suspend fun delete(row: SelectGooglePending): PushResult {
        val notify = row.guests > 0
        val googleId = row.google_id
        if (googleId != null) api.delete(row.calendar_google_id, googleId, notify)
        queries.deleteEvent(row.id)
        return PushResult.DONE
    }

    private suspend fun update(pendingRow: SelectGooglePending): PushResult {
        val googleId =
            pendingRow.google_id ?: run {
                queries.setPending(GoogleCalendarSync.PENDING_CREATE, pendingRow.updated_at, pendingRow.id)
                return create(pendingRow.copy(pending = GoogleCalendarSync.PENDING_CREATE))
            }
        val source = pendingRow.source_calendar_google_id
        val row =
            if (pendingRow.moved_from_calendar_id != null && source != null) {
                move(pendingRow, source, googleId) ?: return PushResult.CONFLICT
            } else {
                pendingRow
            }
        return patch(row, googleId)
    }

    /** Moves the event to its new calendar. Returns the row with its new etag, or null when it could not move. */
    private suspend fun move(pendingRow: SelectGooglePending, source: String, googleId: String): SelectGooglePending? {
        val row = pendingRow
        val notify = row.guests > 0
        val moved =
            try {
                api.move(source, googleId, row.calendar_google_id, notify)
            } catch (error: CloudException.Server) {
                if (error.status !in CLIENT_ERRORS) throw error
                // Google will not move it (no permission on one of the calendars): it stays where it is.
                queries.revertMove(row.id)
                cache.setAside(row, ConflictReason.REFUSED_BY_GOOGLE)
                queries.setPending(null, row.updated_at, row.id)
                row.moved_from_calendar_id?.let(queries::resetSyncState)
                return null
            }
        if (moved == null) {
            cache.detach(row.id, row.fields(), row.pending)
            return null
        }
        val etag = moved.toRemoteEvent()?.etag
        queries.markMoved(etag, row.id)
        return row.copy(etag = etag, moved_from_calendar_id = null)
    }

    private suspend fun patch(row: SelectGooglePending, googleId: String): PushResult {
        val notify = row.guests > 0
        val seriesId = row.recurring_id?.takeIf { row.series != 0L }
        return try {
            val patched =
                if (seriesId != null && row.series == SERIES_FOLLOWING) {
                    split.patch(row, seriesId, notify)
                } else if (seriesId != null) {
                    series.patch(row, seriesId, notify)
                } else {
                    api.patch(
                        row.calendar_google_id,
                        googleId,
                        row.etag,
                        row.fields().toGoogleBody(zones),
                        notify,
                    )
                }
            if (patched == null) {
                // Deleted on Google: the deletion wins, the local version is kept for the user.
                cache.detach(row.id, row.fields(), row.pending)
                PushResult.CONFLICT
            } else {
                val event = patched.toRemoteEvent()
                queries.markPushed(googleId, event?.etag, event?.link, row.updated_at, row.id)
                PushResult.DONE
            }
        } catch (_: EventChanged) {
            val remote = api.event(row.calendar_google_id, googleId)?.toRemoteEvent()
            if (remote == null || remote.cancelled) {
                cache.detach(row.id, row.fields(), row.pending)
            } else {
                cache.setAside(row, ConflictReason.EDITED_ON_GOOGLE)
                cache.applyRemote(row.id, remote)
            }
            PushResult.CONFLICT
        } catch (error: CloudException.Server) {
            if (error.status !in CLIENT_ERRORS) throw error
            // Google will never accept this change (no permission, invalid data): keep it aside.
            cache.setAside(row, ConflictReason.REFUSED_BY_GOOGLE)
            queries.setPending(null, row.updated_at, row.id)
            queries.resetSyncState(row.calendar_id)
            PushResult.CONFLICT
        }
    }

    companion object {
        /** The access roles a change can be written with. */
        internal val PUSH_ROLES = setOf("owner", "writer")

        /** google_event.series: 1 the whole series, 2 this occurrence and the following ones. */
        private const val SERIES_FOLLOWING = 2L
    }
}
