package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_busy
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

/**
 * Reads and edits the Google Calendar cache written by the calendar sync (ADR 0008). Edits change the row and
 * mark it pending; the sync module sends it. The column meanings are in GoogleCalendar.sq.
 */
internal class SqlGoogleEventRepository(
    private val database: MyRoutinesDatabase,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    settings: KeyValueStore? = null,
    private val aliases: PlaceAliases? = null,
    // "Occupato" and "(senza titolo)", from the app's strings; tests pass their own.
    private val labels: suspend () -> Pair<String, String> = {
        getString(Res.string.google_busy) to getString(Res.string.google_untitled)
    },
) : GoogleEventRepository {
    private val queries get() = database.googleCalendarQueries
    private val hidden = HiddenGoogleEvents(settings)
    private val attendance = GoogleAttendance(settings)
    private val rules = GoogleSeriesRules(zones)
    private val mapper = GoogleEventMapper(zones, rules)
    private val series = GoogleSeriesWriter(database, rules, clock)

    override fun observeItems(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>> =
        queries
            .selectEventsBetween(
                from = from.atStartOfDayIn(zone).toEpochMilliseconds() - DAY_MS,
                to = to.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds() + DAY_MS,
            ).asFlow()
            .mapToList(dispatchers.io)
            .combine(hidden.observe()) { rows, gone -> rows.filterNot { it.id in gone } }
            .combine(attendance.observe()) { rows, choices ->
                val (busy, untitled) = labels()
                rows
                    .map { with(mapper) { it.toItem(zone, busy, untitled) }.attended(choices) }
                    .filter { it.start.date <= to && it.end.date >= from }
            }.itemsAtSavedPlaces(aliases)

    override suspend fun setHidden(id: String, hidden: Boolean) = this.hidden.set(id, hidden)

    override fun observe(id: String): Flow<GoogleEvent?> =
        queries
            .selectGoogleEvent(id)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { row -> row?.takeIf { it.pending != PENDING_DELETE }?.let { with(mapper) { it.toDomain() } } }

    override fun observeWritableCalendars(): Flow<List<GoogleCalendarRef>> =
        queries
            .selectCalendars()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows
                    .filter { it.selected == 1L && it.writable == 1L && it.access_role in WRITER_ROLES }
                    .map { GoogleCalendarRef(it.id, it.title, it.color.toInt(), it.is_primary == 1L) }
                    .sortedByDescending { it.primary }
            }

    override suspend fun create(calendarId: String, event: CalendarEvent): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val id = ids.newId()
            val fields = event.toGoogleFields(event.timeZone.id)
            val now = now()
            queries.insertEvent(
                id = id,
                calendar_id = calendarId,
                google_id = null,
                etag = null,
                title = event.title,
                notes = event.notes,
                location = database.withAddress(event.location),
                start_at = fields.startAt,
                end_at = fields.endAt,
                start_date = fields.startDate,
                end_date = fields.endDate,
                time_zone = fields.timeZone,
                busy = 1,
                recurring_id = null,
                guests = 0,
                can_edit = 1,
                link = null,
                pending = PENDING_CREATE,
                created_at = now,
                updated_at = now,
            )
            val label = database.labelIn(calendarId, event.labelId)
            queries.setEventColorId(GoogleEventColors.idFor(event.color), label, id)
            id
        }
    }

    override suspend fun update(id: String, event: CalendarEvent, calendarId: String?): Outcome<Unit> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missingGoogleEvent(id)
            // Keep the event's own zone on Google; the instants are what matter here.
            val fields = event.toGoogleFields(row.time_zone ?: event.timeZone.id)
            queries.updateLocal(
                title = event.title,
                notes = event.notes,
                location = database.withAddress(event.location),
                start_at = fields.startAt,
                end_at = fields.endAt,
                start_date = fields.startDate,
                end_date = fields.endDate,
                time_zone = fields.timeZone,
                pending = if (row.google_id == null) PENDING_CREATE else PENDING_UPDATE,
                updated_at = now(),
                id = id,
            )
            // A label belongs to its calendar: another calendar keeps it only if it has the same one.
            val moved = calendarId != null && calendarId != row.calendar_id && row.recurring_id == null
            val label = if (moved) database.labelIn(calendarId.orEmpty(), event.labelId) else event.labelId
            queries.setEventColorId(GoogleEventColors.idFor(event.color), label, id)
            if (calendarId != null && calendarId != row.calendar_id && row.recurring_id == null) {
                queries.moveLocal(calendarId, now(), id)
            }
        }
    }

    override suspend fun updateSeries(id: String, event: CalendarEvent, following: Boolean): Outcome<Unit> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { series.update(id, event, following) }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            keepInTrash(id)
            queries.setPending(PENDING_DELETE, now(), id)
        }

    override suspend fun undoDelete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missingGoogleEvent(id)
            // Re-sending the same values is harmless; a row never sent goes back to being created.
            database.googleTrashQueries.delete(id)
            queries.setPending(if (row.google_id == null) PENDING_CREATE else PENDING_UPDATE, now(), id)
        }

    /** What is on Google can be restored from the Trash (ADR 0046). */
    private fun keepInTrash(id: String) {
        val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: return
        val googleId = row.google_id ?: return
        val calendar = queries.selectCalendars().executeAsList().firstOrNull { it.id == row.calendar_id } ?: return
        database.googleTrashQueries.insert(
            id,
            calendar.google_id,
            googleId,
            row.title,
            row.notes,
            row.location,
            row.start_at,
            row.end_at,
            row.start_date,
            row.end_date,
            row.time_zone,
            row.guests,
            now(),
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
