package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

/**
 * One Google Calendar pass (ADR 0008): the account's calendar list, then local changes up, then each selected
 * calendar down, incrementally with its sync token. Google is the source of truth; a local change that loses
 * is kept in the event's conflict column for the user to apply again or discard.
 */
internal class GoogleCalendarSync(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    ids: IdGenerator,
    clock: Clock,
    zones: ZoneProvider,
    private val copier: GoogleCopier? = null,
    importSync: GoogleEventImportSync,
    private val commitments: ConvertedCommitments? = null,
    private val restored: RestoredCommitments? = null,
    private val projectColors: ProjectLabelPass? = null,
) {
    private val queries get() = database.googleCalendarQueries
    private val cache = GoogleEventCache(database, ids, clock)
    private val calendarList = GoogleCalendarList(database, api, ids, clock)
    private val labels = GoogleLabelSync(database, api)
    private val series = GoogleSeriesPush(database, api, zones)
    private val push = GooglePush(database, api, zones, cache, series, GoogleSeriesSplit(database, api, zones, series))
    private val download = GoogleDownload(database, api, clock, importSync, cache, copier?.deletions)

    suspend fun run(distributedWriter: Boolean = false): CalendarReport {
        calendarList.refresh()
        labels.refresh()
        commitments?.apply()
        projectColors?.run()
        val (uploaded, conflicts) = push.run()
        // After the push: a deletion still waiting goes first, then the restore.
        restored?.run()
        val copies = copier?.run(distributedWriter) ?: CopyReport()
        val downloaded =
            queries
                .selectCalendars()
                .executeAsList()
                .filter { it.selected == 1L }
                .sumOf { download.run(it, distributedWriter) }
        return CalendarReport(
            downloaded,
            uploaded,
            conflicts,
            copies.copied + copies.removed,
            copies.refused,
            copies.refusals,
        )
    }

    /** The primary calendar's id is the account's address. */
    suspend fun accountEmail(): String? = api.calendars().firstOrNull { it.primary }?.googleId

    companion object {
        const val PENDING_CREATE = "CREATE"
        const val PENDING_UPDATE = "UPDATE"
        const val PENDING_DELETE = "DELETE"
    }
}
