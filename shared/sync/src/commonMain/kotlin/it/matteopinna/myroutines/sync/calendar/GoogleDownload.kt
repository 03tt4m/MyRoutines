package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** Past events kept for the calendar and the reviews; ahead, a little over a year. */
private val WINDOW_BEHIND = 90.days
private val WINDOW_AHEAD = 400.days

/** The window moves forward once less than this is left ahead. */
private val WINDOW_MARGIN = 300.days

/** One calendar down from Google into the cache, and into the imported copies that follow it. */
internal class GoogleDownload(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val clock: Clock,
    private val importSync: GoogleEventImportSync,
    private val cache: GoogleEventCache,
    private val taskCopies: TaskCopyDeletions?,
) {
    private val queries get() = database.googleCalendarQueries

    /**
     * Downloads one calendar. Full when it has no token, the token expired, or the window needs to move
     * forward; incremental otherwise. Returns how many events changed.
     */
    suspend fun run(calendar: Google_calendar, distributedWriter: Boolean = false): Int {
        val now = clock.now()
        val token = calendar.sync_token
        val windowEnd = calendar.window_end
        val fresh = token != null && windowEnd != null && windowEnd > (now + WINDOW_MARGIN).toEpochMilliseconds()
        if (fresh) {
            try {
                val page = api.events(calendar.google_id, token, null, null)
                taskCopies?.apply(calendar.google_id, page.events, distributedWriter)
                return apply(calendar, page, full = false, windowEnd = windowEnd).also { fillSeriesRules(calendar) }
            } catch (_: SyncTokenExpired) {
                // Fall through to a full download.
            }
        }
        val to = now + WINDOW_AHEAD
        val page = api.events(calendar.google_id, null, now - WINDOW_BEHIND, to)
        return apply(
            calendar,
            page,
            full = true,
            windowEnd = to.toEpochMilliseconds(),
        ).also { fillSeriesRules(calendar) }
    }

    /**
     * Step 22g: the repeat rule of each series of a writable calendar that has none yet, read from the series
     * itself (the download lists occurrences only). One call per series, and only when its occurrences changed
     * or after a full download. A series Google no longer has, or one the account cannot read, gets an empty rule.
     */
    private suspend fun fillSeriesRules(calendar: Google_calendar) {
        queries.selectSeriesWithoutRule(calendar.id).executeAsList().forEach { seriesId ->
            val master =
                try {
                    api.event(calendar.google_id, seriesId)
                } catch (error: CloudException.Server) {
                    if (error.status !in CLIENT_ERRORS) throw error
                    null
                }
            queries.setSeriesRule(master?.ruleLines().orEmpty(), calendar.id, seriesId)
        }
    }

    private fun apply(calendar: Google_calendar, page: EventPage, full: Boolean, windowEnd: Long?): Int {
        var changed = 0
        database.transaction {
            if (full) queries.clearSeriesRules(calendar.id)
            val seen = mutableSetOf<String>()
            page.events.forEach { json ->
                val remote = json.toRemoteEvent() ?: return@forEach
                seen += remote.googleId
                if (applyOne(calendar, remote)) changed++
            }
            if (full) changed += dropMissing(calendar, seen)
            queries.setSyncState(page.syncToken, windowEnd, cache.now(), calendar.id)
        }
        return changed
    }

    /** Brings one downloaded event into the cache; true when something changed. */
    private fun applyOne(calendar: Google_calendar, remote: RemoteEvent): Boolean {
        val existing = queries.selectByGoogleId(calendar.id, remote.googleId).executeAsOneOrNull()
        return when {
            remote.cancelled -> {
                queries.deleteGoogleEventImportBySource(calendar.google_id, remote.googleId)
                val pending = existing?.pending
                if (existing != null && pending != null && pending != GoogleCalendarSync.PENDING_DELETE) {
                    cache.detach(existing.id, existing.fields(), pending)
                } else if (existing != null) {
                    queries.deleteEvent(existing.id)
                }
                existing != null
            }

            existing == null -> {
                cache.insert(calendar.id, remote)
                importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                true
            }

            existing.etag == remote.etag -> {
                // A failed push may have refreshed the cache before this download page arrived.
                importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                false
            }

            else -> {
                val pending = existing.pending
                if (pending != null) {
                    val conflict = conflictJson(existing.fields(), pending, ConflictReason.EDITED_ON_GOOGLE)
                    queries.setConflict(conflict.toString(), existing.id)
                }
                cache.applyRemote(existing.id, remote)
                importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                true
            }
        }
    }

    /** After a full download, synced events Google no longer lists are removed. Returns how many. */
    private fun dropMissing(calendar: Google_calendar, seen: Set<String>): Int {
        var removed = 0
        queries
            .selectSyncedGoogleIds(calendar.id)
            .executeAsList()
            .filter { it.google_id !in seen }
            .forEach {
                it.google_id?.let { googleId -> queries.deleteGoogleEventImportBySource(calendar.google_id, googleId) }
                queries.deleteEvent(it.id)
                removed++
            }
        return removed
    }
}
