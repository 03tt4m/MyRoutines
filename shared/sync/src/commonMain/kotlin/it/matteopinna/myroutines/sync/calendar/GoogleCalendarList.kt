package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.toLong
import kotlin.time.Clock

/** Keeps the account's calendar list as Google has it; calendars that disappeared take their cache with them. */
internal class GoogleCalendarList(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    private val queries get() = database.googleCalendarQueries

    suspend fun refresh() {
        val remote = api.calendars()
        val now = clock.now().toEpochMilliseconds()
        database.transaction {
            val local = queries.selectAllCalendars().executeAsList().associateBy { it.google_id }
            remote.forEach { calendar ->
                val existing = local[calendar.googleId]
                if (existing == null) insert(calendar, now) else update(existing.id, calendar, now)
            }
            val listed = remote.mapTo(mutableSetOf()) { it.googleId }
            local.values
                .filter { it.google_id !in listed && it.removed_at == null }
                .forEach {
                    queries.deleteGoogleEventImportsByCalendar(it.google_id)
                    queries.markCalendarRemoved(now, now, it.id)
                    queries.deleteCalendarEvents(it.id)
                    queries.resetSyncState(it.id)
                }
        }
    }

    private fun insert(calendar: RemoteCalendar, now: Long) {
        queries.insertCalendar(
            id = ids.newId(),
            google_id = calendar.googleId,
            title = calendar.title,
            color = calendar.color.toLong(),
            access_role = calendar.accessRole,
            is_primary = calendar.primary.toLong(),
            selected = (calendar.primary || calendar.shownInGoogle).toLong(),
            // Spec v0.3 E2-E3: Google stays authoritative until the user enables writing.
            writable = 0L,
            created_at = now,
            updated_at = now,
        )
    }

    private fun update(id: String, calendar: RemoteCalendar, now: Long) {
        queries.updateCalendarInfo(
            title = calendar.title,
            color = calendar.color.toLong(),
            access_role = calendar.accessRole,
            is_primary = calendar.primary.toLong(),
            updated_at = now,
            id = id,
        )
    }
}
