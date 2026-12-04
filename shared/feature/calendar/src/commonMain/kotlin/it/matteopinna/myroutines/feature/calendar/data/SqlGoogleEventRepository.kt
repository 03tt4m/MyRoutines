package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectEventsBetween
import it.matteopinna.myroutines.database.SelectGoogleEvent
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleRule
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_busy
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Instant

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
    /** "Occupato" and "(senza titolo)": read from the app's strings, replaced in tests (no UI there). */
    private val labels: suspend () -> Pair<String, String> = {
        getString(Res.string.google_busy) to getString(Res.string.google_untitled)
    },
) : GoogleEventRepository {
    private val queries get() = database.googleCalendarQueries

    override fun observeItems(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>> =
        queries
            .selectEventsBetween(
                from = from.atStartOfDayIn(zone).toEpochMilliseconds() - DAY_MS,
                to = to.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds() + DAY_MS,
            ).asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                val (busy, untitled) = labels()
                rows
                    .map { it.toItem(zone, busy, untitled) }
                    .filter { it.start.date <= to && it.end.date >= from }
            }

    override fun observe(id: String): Flow<GoogleEvent?> =
        queries
            .selectGoogleEvent(id)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { row -> row?.takeIf { it.pending != PENDING_DELETE }?.toDomain() }

    override fun observeWritableCalendars(): Flow<List<GoogleCalendarRef>> =
        queries
            .selectCalendars()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows
                    .filter { it.selected == 1L && it.writable == 1L && it.access_role in WRITER_ROLES }
                    .map { GoogleCalendarRef(it.id, it.title, it.color.toInt()) }
            }

    override suspend fun create(calendarId: String, event: CalendarEvent): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val id = ids.newId()
            val fields = event.toFields(event.timeZone.id)
            val now = now()
            queries.insertEvent(
                id = id,
                calendar_id = calendarId,
                google_id = null,
                etag = null,
                title = event.title,
                notes = event.notes,
                location = event.location,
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
            id
        }
    }

    override suspend fun update(id: String, event: CalendarEvent, calendarId: String?): Outcome<Unit> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missing(id)
            // Keep the event's own zone on Google; the instants are what matter here.
            val fields = event.toFields(row.time_zone ?: event.timeZone.id)
            queries.updateLocal(
                title = event.title,
                notes = event.notes,
                location = event.location,
                start_at = fields.startAt,
                end_at = fields.endAt,
                start_date = fields.startDate,
                end_date = fields.endDate,
                time_zone = fields.timeZone,
                pending = if (row.google_id == null) PENDING_CREATE else PENDING_UPDATE,
                updated_at = now(),
                id = id,
            )
            if (calendarId != null && calendarId != row.calendar_id && row.recurring_id == null) {
                queries.moveLocal(calendarId, now(), id)
            }
        }
    }

    override suspend fun updateSeries(id: String, event: CalendarEvent): Outcome<Unit> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missing(id)
            val series = row.recurring_id ?: throw missing(id)
            val now = now()
            queries.updateSeriesLocal(event.title, event.notes, event.location, id, now, row.calendar_id, series)
            updateSeriesRule(row, event)
            val fields = event.toFields(row.time_zone ?: event.timeZone.id)
            val duration = fields.endAt - fields.startAt
            val zone = seriesZone(row.time_zone)
            val oldDate =
                row.start_date?.let(LocalDate::parse)
                    ?: Instant.fromEpochMilliseconds(row.start_at).toLocalDateTime(zone).date
            val wantedDate =
                fields.startDate?.let(LocalDate::parse)
                    ?: Instant.fromEpochMilliseconds(fields.startAt).toLocalDateTime(zone).date
            val shiftDays = oldDate.daysUntil(wantedDate)
            val wantedTime =
                if (fields.startDate ==
                    null
                ) {
                    Instant.fromEpochMilliseconds(fields.startAt).toLocalDateTime(zone).time
                } else {
                    null
                }
            if (shiftDays == 0 && duration == row.end_at - row.start_at && fields.startAt == row.start_at) return@write
            queries.setSeriesOccurrenceFields(
                fields.startAt,
                fields.endAt,
                fields.startDate,
                fields.endDate,
                fields.timeZone,
                id,
            )
            queries.selectSeriesOccurrences(row.calendar_id, series, id).executeAsList().forEach { occurrence ->
                val startDate = occurrence.start_date
                if (startDate != null) {
                    val start = LocalDate.parse(startDate).plus(shiftDays, DateTimeUnit.DAY)
                    val end =
                        (
                            occurrence.end_date?.let(LocalDate::parse)
                                ?: LocalDate.parse(startDate).plus(1, DateTimeUnit.DAY)
                        ).plus(shiftDays, DateTimeUnit.DAY)
                    val startAt = start.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
                    val endAt = end.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
                    queries.setSeriesOccurrenceFields(
                        startAt,
                        endAt,
                        start.toString(),
                        end.toString(),
                        null,
                        occurrence.id,
                    )
                } else {
                    val oldStart = Instant.fromEpochMilliseconds(occurrence.start_at).toLocalDateTime(zone)
                    val start =
                        LocalDateTime(oldStart.date.plus(shiftDays, DateTimeUnit.DAY), wantedTime ?: oldStart.time)
                            .toInstant(zone)
                            .toEpochMilliseconds()
                    queries.setSeriesOccurrenceFields(
                        start,
                        start + duration,
                        null,
                        null,
                        occurrence.time_zone,
                        occurrence.id,
                    )
                }
            }
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) { queries.setPending(PENDING_DELETE, now(), id) }

    override suspend fun undoDelete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missing(id)
            // Re-sending the same values is harmless; a row never sent goes back to being created.
            queries.setPending(if (row.google_id == null) PENDING_CREATE else PENDING_UPDATE, now(), id)
        }

    private fun SelectEventsBetween.toItem(zone: TimeZone, busyLabel: String, untitled: String): CalendarItem {
        val allDay = start_date != null
        val (start, end) = span(start_date, end_date, start_at, end_at, zone)
        return CalendarItem(
            key = "google-$id",
            ref = ItemRef.Google(id),
            type = if (busy == 1L && in_planner == 1L) ItemType.GOOGLE else ItemType.GOOGLE_FREE,
            title =
                when (privacy) {
                    PRIVACY_BUSY -> busyLabel
                    else -> title.ifBlank { untitled }
                },
            start = start,
            end = end,
            allDay = allDay,
            color = calendar_color.toInt(),
            recurring = recurring_id != null,
            location = if (privacy == PRIVACY_FULL) location else "",
            editable =
                privacy == PRIVACY_FULL && writable == 1L && access_role in WRITER_ROLES && can_edit == 1L &&
                    guests == 0L,
            projectReference =
                google_id
                    ?.takeIf { it.isNotBlank() }
                    ?.let { ProjectCalendarEventReference.google(calendar_google_id, it) },
        )
    }

    /**
     * Step 22g: a new rule for the whole series travels with this occurrence, the other cached occurrences show it
     * at once. A rule the app cannot show stays as Google has it.
     */
    private fun updateSeriesRule(row: SelectGoogleEvent, event: CalendarEvent) {
        val series = row.recurring_id ?: return
        val stored =
            seriesRule(series, row.pending_rule ?: row.series_rule, row.start_date, row.start_at, row.time_zone)
        if (stored == null || !event.recurrence.repeats || event.recurrence == stored) return
        val rule = GoogleRule.format(event.recurrence, allDay = row.start_date != null, seriesZone(row.time_zone))
        queries.setPendingRule(rule, row.id)
        queries.showSeriesRuleLocal(rule, row.calendar_id, series)
    }

    /** The rule of an occurrence's series, read on the occurrence's day in the series' zone. */
    private fun seriesRule(
        recurringId: String?,
        rule: String?,
        startDate: String?,
        startAt: Long,
        zoneId: String?,
    ): Recurrence? {
        if (recurringId == null) return null
        val zone = seriesZone(zoneId)
        val day = startDate?.let(LocalDate::parse) ?: Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone).date
        return GoogleRule.parse(rule, day, zone)
    }

    private fun seriesZone(id: String?): TimeZone =
        id?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: zones.current()

    private fun SelectGoogleEvent.toDomain(): GoogleEvent {
        val zone = zones.current()
        val (start, end) = span(start_date, end_date, start_at, end_at, zone)
        val allDay = start_date != null
        val masked = privacy != PRIVACY_FULL
        val rule = seriesRule(recurring_id, pending_rule ?: series_rule, start_date, start_at, time_zone)
        val event =
            CalendarEvent(
                id = id,
                title = if (privacy == PRIVACY_BUSY) "" else title,
                startDate = start.date,
                startTime = if (allDay) null else start.time,
                endDate = end.date,
                endTime = if (allDay) null else end.time,
                timeZone = zone,
                notes = if (masked) "" else notes,
                location = if (masked) "" else location,
                recurrence = rule ?: Recurrence.NONE,
            )
        return GoogleEvent(
            id = id,
            calendar = GoogleCalendarRef(calendar_id, calendar_title, calendar_color.toInt()),
            event = event,
            editable = !masked && writable == 1L && access_role in WRITER_ROLES && can_edit == 1L,
            guests = guests.toInt(),
            occurrence = recurring_id != null,
            seriesRecurrence = rule,
            link = link,
            masked = masked,
            projectReference =
                google_id
                    ?.takeIf { it.isNotBlank() }
                    ?.let { ProjectCalendarEventReference.google(calendar_google_id, it) },
        )
    }

    /** Device-local start and end; all-day events end on the last day they cover, as [CalendarItem] wants. */
    private fun span(
        startDate: String?,
        endDate: String?,
        startAt: Long,
        endAt: Long,
        zone: TimeZone,
    ): Pair<LocalDateTime, LocalDateTime> {
        if (startDate != null) {
            val first = LocalDate.parse(startDate)
            val exclusiveEnd = endDate?.let(LocalDate::parse) ?: first.plus(1, DateTimeUnit.DAY)
            val last = maxOf(first, exclusiveEnd.minus(1, DateTimeUnit.DAY))
            return first.atTime(0, 0) to last.atTime(0, 0)
        }
        return Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone) to
            Instant.fromEpochMilliseconds(endAt).toLocalDateTime(zone)
    }

    private class Fields(
        val startAt: Long,
        val endAt: Long,
        val startDate: String?,
        val endDate: String?,
        val timeZone: String?,
    )

    /** All-day: ISO dates with Google's exclusive end, instants at UTC midnight. Timed: instants. */
    private fun CalendarEvent.toFields(zoneId: String): Fields {
        val start = startTime
        val end = endTime
        if (start == null || end == null) {
            val exclusiveEnd = endDate.plus(1, DateTimeUnit.DAY)
            return Fields(
                startAt = startDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                endAt = exclusiveEnd.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                startDate = startDate.toString(),
                endDate = exclusiveEnd.toString(),
                timeZone = null,
            )
        }
        return Fields(
            startAt = LocalDateTime(startDate, start).toInstant(timeZone).toEpochMilliseconds(),
            endAt = LocalDateTime(endDate, end).toInstant(timeZone).toEpochMilliseconds(),
            startDate = null,
            endDate = null,
            timeZone = zoneId,
        )
    }

    private fun missing(id: String) = IllegalStateException(AppError.NotFound("google_event", id).message)

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
        const val PENDING_CREATE = "CREATE"
        const val PENDING_UPDATE = "UPDATE"
        const val PENDING_DELETE = "DELETE"
        const val PRIVACY_FULL = "FULL"
        const val PRIVACY_BUSY = "BUSY"
        val WRITER_ROLES = setOf("owner", "writer")
    }
}
