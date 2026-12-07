package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGoogleConflicts
import it.matteopinna.myroutines.database.toLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock

/** How much of a calendar's events the app shows (spec C6 privacy levels). */
enum class CalendarPrivacy { FULL, TITLE, BUSY }

/** A local version of a Google event that was set aside, as the settings list shows it. */
data class CalendarConflict(
    val eventId: String,
    val title: String,
    val calendar: String,
    val reason: ConflictReason,
)

/** A Google source changed after its internal copy was edited in MyRoutines. */
data class GoogleImportConflict(
    val eventId: String,
    val localTitle: String,
    val googleTitle: String,
    val calendar: String,
)

/**
 * The Google Calendar cache as Settings > Google Calendar reads and changes it: calendars and their options,
 * the changes waiting to go out, the versions set aside (ADR 0008). Keeps SQL out of the ViewModel. The
 * cache is device-local and outside sync and backup, so these writes do not go through the outbox.
 */
class GoogleCalendarSettingsStore(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val queries get() = database.googleCalendarQueries

    fun observeCalendars(): Flow<List<Google_calendar>> = queries.selectCalendars().asFlow().mapToList(dispatchers.io)

    fun observePending(): Flow<Long> = queries.countPending().asFlow().mapToOne(dispatchers.io)

    /** Changes that cannot leave because their calendar is no longer writable from the app. */
    fun observeBlockedPending(): Flow<Long> =
        queries
            .selectGooglePending()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.count { it.writable != 1L || it.access_role !in GooglePush.PUSH_ROLES }.toLong() }

    fun observeConflicts(): Flow<List<CalendarConflict>> =
        queries
            .selectGoogleConflicts()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toConflict() } }

    fun observeImportConflicts(): Flow<List<GoogleImportConflict>> =
        queries
            .selectGoogleEventImportConflicts()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
                    GoogleImportConflict(
                        eventId = it.calendar_event_id,
                        localTitle = it.local_title,
                        googleTitle = it.conflict_title.orEmpty(),
                        calendar = it.calendar_title ?: it.google_calendar_id,
                    )
                }
            }

    suspend fun setOptions(
        calendarId: String,
        selected: Boolean,
        writable: Boolean,
        inPlanner: Boolean,
        privacy: CalendarPrivacy,
    ) = withContext(dispatchers.io) {
        queries.setCalendarOptions(
            selected.toLong(),
            writable.toLong(),
            inPlanner.toLong(),
            privacy.name,
            clock.now().toEpochMilliseconds(),
            calendarId,
        )
    }

    /** Puts the set-aside version back as a local change: it goes to Google at the next pass. */
    suspend fun applyMine(eventId: String) =
        withContext(dispatchers.io) {
            database.transaction {
                val row = queries.selectGoogleEvent(eventId).executeAsOneOrNull() ?: return@transaction
                val saved = row.conflict?.let { Json.parseToJsonElement(it).jsonObject } ?: return@transaction
                val pending =
                    when {
                        row.google_id == null -> GoogleCalendarSync.PENDING_CREATE
                        saved.text("pending") == GoogleCalendarSync.PENDING_DELETE -> GoogleCalendarSync.PENDING_DELETE
                        else -> GoogleCalendarSync.PENDING_UPDATE
                    }
                queries.updateLocal(
                    title = saved.text("title").orEmpty(),
                    notes = saved.text("notes").orEmpty(),
                    location = saved.text("location").orEmpty(),
                    start_at = saved.number("startAt") ?: row.start_at,
                    end_at = saved.number("endAt") ?: row.end_at,
                    start_date = saved.text("startDate"),
                    end_date = saved.text("endDate"),
                    time_zone = saved.text("timeZone"),
                    pending = pending,
                    updated_at = clock.now().toEpochMilliseconds(),
                    id = row.id,
                )
                queries.setConflict(null, row.id)
            }
        }

    /** Keeps what Google has. A version that exists only here (deleted on Google) goes away. */
    suspend fun discard(eventId: String) =
        withContext(dispatchers.io) {
            database.transaction {
                val row = queries.selectGoogleEvent(eventId).executeAsOneOrNull() ?: return@transaction
                if (row.google_id == null && row.pending == null) {
                    queries.deleteEvent(row.id)
                } else {
                    queries.setConflict(null, row.id)
                }
            }
        }

    private fun SelectGoogleConflicts.toConflict(): CalendarConflict {
        val reason =
            runCatching { Json.parseToJsonElement(conflict.orEmpty()).jsonObject.text("reason") }
                .getOrNull()
                ?.let { name -> ConflictReason.entries.firstOrNull { it.name == name } }
                ?: ConflictReason.EDITED_ON_GOOGLE
        return CalendarConflict(id, title, calendar_title, reason)
    }

    private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.number(name: String): Long? = this[name]?.jsonPrimitive?.longOrNull
}
