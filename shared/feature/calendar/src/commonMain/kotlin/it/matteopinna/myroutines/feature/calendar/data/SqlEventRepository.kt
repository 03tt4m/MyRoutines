package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Calendar_event
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.daysFromBits
import it.matteopinna.myroutines.feature.calendar.domain.toBits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Duration

internal class SqlEventRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val ledger: ActivityLedger,
) : EventRepository,
    GoogleEventImportRepository {
    private val events = database.calendarEventQueries
    private val google = database.googleCalendarQueries

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<CalendarEvent>> =
        events
            .selectInRange(from = from.toString(), to = to.toString())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain(zones) } }

    override fun observe(id: String): Flow<CalendarEvent?> =
        events
            .selectById(id)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { row -> row?.takeIf { it.deleted_at == null }?.toDomain(zones) }

    override suspend fun save(event: CalendarEvent): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { put(event, now()) }
    }

    override fun observeTracked(reference: ProjectCalendarEventReference): Flow<Boolean> {
        val calendarId = reference.calendarId
        if (reference.source != ProjectCalendarSource.GOOGLE || calendarId.isNullOrBlank()) return flowOf(false)
        return google
            .selectGoogleEventImportBySource(calendarId, reference.eventId)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { imported ->
                imported?.let { link ->
                    val event = events.selectById(link.calendar_event_id).executeAsOneOrNull()
                    event != null && event.deleted_at == null
                } == true
            }
    }

    override suspend fun importAndTrack(
        event: CalendarEvent,
        reference: ProjectCalendarEventReference,
    ): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        val calendarId = reference.calendarId
        if (reference.source != ProjectCalendarSource.GOOGLE || calendarId.isNullOrBlank()) {
            return Outcome.Failure(
                AppError.Validation("source", "Not a Google event", AppError.Validation.Reason.INVALID),
            )
        }
        return database.write(dispatchers) {
            val existing = google.selectGoogleEventImportBySource(calendarId, reference.eventId).executeAsOneOrNull()
            if (existing != null) {
                val importedEvent = events.selectById(existing.calendar_event_id).executeAsOneOrNull()
                if (importedEvent != null && importedEvent.deleted_at == null) return@write existing.calendar_event_id
                google.deleteGoogleEventImport(existing.id)
            }
            val id =
                put(
                    event.copy(
                        id = "",
                        recurrence = Recurrence.NONE,
                        excludedDates = emptySet(),
                        origin = EventOrigin.USER,
                    ),
                    now(),
                )
            val row = events.selectById(id).executeAsOne()
            val timestamp = now()
            google.insertGoogleEventImport(
                id = ids.newId(),
                calendar_event_id = id,
                google_calendar_id = calendarId,
                google_event_id = reference.eventId,
                source_title = row.title,
                source_notes = row.notes,
                source_location = row.location,
                source_start_date = row.start_date,
                source_start_minute = row.start_minute,
                source_end_date = row.end_date,
                source_end_minute = row.end_minute,
                source_time_zone = row.time_zone,
                created_at = timestamp,
                updated_at = timestamp,
            )
            id
        }
    }

    override suspend fun saveOccurrence(
        seriesId: String,
        occurrence: LocalDate,
        edited: CalendarEvent,
        scope: EditScope,
    ): Outcome<String> {
        edited.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val now = now()
            val series = events.selectById(seriesId).executeAsOne().toDomain(zones)
            when (effectiveScope(series, occurrence, scope)) {
                EditScope.ALL -> {
                    // The editor shows the occurrence: move the whole series by the same number of days.
                    val shift = occurrence.daysUntil(edited.startDate)
                    val start = series.startDate.plus(shift, DateTimeUnit.DAY)
                    put(
                        edited.copy(
                            id = seriesId,
                            startDate = start,
                            endDate = start.plus(edited.spanDays, DateTimeUnit.DAY),
                            excludedDates =
                                series.excludedDates.mapTo(
                                    mutableSetOf(),
                                ) { it.plus(shift, DateTimeUnit.DAY) },
                        ),
                        now,
                    )
                }

                EditScope.THIS -> {
                    put(series.copy(excludedDates = series.excludedDates + occurrence), now)
                    put(edited.copy(id = "", recurrence = Recurrence.NONE, excludedDates = emptySet()), now)
                }

                EditScope.FOLLOWING -> {
                    put(series.endingBefore(occurrence), now)
                    put(
                        edited.copy(
                            id = "",
                            excludedDates =
                                series.excludedDates.filterTo(mutableSetOf()) {
                                    it >
                                        occurrence
                                },
                        ),
                        now,
                    )
                }
            }
        }
    }

    override suspend fun delete(id: String, occurrence: LocalDate?, scope: EditScope): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            val series = events.selectById(id).executeAsOne().toDomain(zones)
            when (if (occurrence == null) EditScope.ALL else effectiveScope(series, occurrence, scope)) {
                EditScope.ALL -> {
                    events.setDeleted(deletedAt = now, updatedAt = now, id = id)
                    google.deleteGoogleEventImportByEvent(id)
                    record(id)
                }

                EditScope.THIS -> {
                    put(series.copy(excludedDates = series.excludedDates + requireNotNull(occurrence)), now)
                }

                EditScope.FOLLOWING -> {
                    put(series.endingBefore(requireNotNull(occurrence)), now)
                }
            }
            Unit
        }

    override suspend fun restore(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            events.restore(updatedAt = now(), id = id)
            record(id)
        }

    override suspend fun replacePlannerBlocks(
        day: LocalDate,
        fromMinute: Int,
        blocks: List<CalendarEvent>,
    ): Outcome<Unit> {
        blocks.firstNotNullOfOrNull { it.validate() }?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val now = now()
            events
                .selectPlannerBlocks(day.toString())
                .executeAsList()
                .filter { (it.start_minute ?: 0L) >= fromMinute }
                .forEach { old ->
                    events.setDeleted(deletedAt = now, updatedAt = now, id = old.id)
                    record(old.id)
                }
            blocks.forEach { put(it.copy(id = "", origin = EventOrigin.PLANNER), now) }
        }
    }

    override suspend fun logGoalBlock(id: String, occurrence: LocalDate): Outcome<Unit> =
        database.write(dispatchers) {
            val event = events.selectById(id).executeAsOneOrNull()?.toDomain(zones) ?: error("Event $id not found")
            val goalId = event.goalId ?: error("Event $id is not a goal block")
            val startTime = event.startTime ?: error("Event $id has no time")
            val endTime = event.endTime ?: error("Event $id has no time")
            val start = occurrence.atTime(startTime).toInstant(event.timeZone)
            val end = occurrence.plus(event.spanDays, DateTimeUnit.DAY).atTime(endTime).toInstant(event.timeZone)
            if (end <= start) return@write
            if (database.activityEntryQueries.countForGoalAt(goalId, start.toEpochMilliseconds()).executeAsOne() > 0) {
                return@write
            }
            ledger.insert(
                LedgerEntry(
                    source = "MANUAL",
                    title = event.title,
                    startedAt = start,
                    endedAt = end,
                    duration = end - start,
                    pause = Duration.ZERO,
                    outcome = "COMPLETED",
                    goalId = goalId,
                ),
            )
        }

    /** A single event, or the first occurrence of a series, has no "this one only" or "from here on". */
    private fun effectiveScope(series: CalendarEvent, occurrence: LocalDate, scope: EditScope): EditScope =
        when {
            !series.recurrence.repeats -> EditScope.ALL
            scope == EditScope.FOLLOWING && occurrence <= series.startDate -> EditScope.ALL
            else -> scope
        }

    private fun CalendarEvent.endingBefore(occurrence: LocalDate): CalendarEvent =
        copy(
            recurrence = recurrence.copy(until = occurrence.minus(1, DateTimeUnit.DAY)),
            excludedDates = excludedDates.filterTo(mutableSetOf()) { it < occurrence },
        )

    /** Inserts (blank id) or updates, and queues the change for sync. Returns the id. */
    private fun put(event: CalendarEvent, now: Long): String {
        val existing = event.id.takeIf { it.isNotBlank() }?.let { events.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        val title = event.title.trim()
        val recurrence = event.recurrence
        val days = if (recurrence.frequency == Frequency.WEEKLY) recurrence.days.toBits().toLong() else 0L
        val excluded = event.excludedDates.sorted().joinToString(",")
        if (existing == null) {
            events.insert(
                id = id,
                title = title,
                notes = event.notes,
                location = event.location.trim(),
                kind = event.kind.name,
                start_date = event.startDate.toString(),
                start_minute = event.startTime?.minuteOfDay(),
                end_date = event.endDate.toString(),
                end_minute = event.endTime?.minuteOfDay(),
                time_zone = event.timeZone.id,
                color = event.color.toLong(),
                task_id = event.taskId,
                recurrence = recurrence.frequency.name,
                repeat_interval = recurrence.interval.toLong(),
                repeat_days = days,
                repeat_until = recurrence.until?.toString(),
                excluded_dates = excluded,
                created_at = now,
                updated_at = now,
                origin = event.origin.name,
                goal_id = event.goalId,
                presence = event.presence.name,
            )
        } else {
            events.update(
                title = title,
                notes = event.notes,
                location = event.location.trim(),
                kind = event.kind.name,
                startDate = event.startDate.toString(),
                startMinute = event.startTime?.minuteOfDay(),
                endDate = event.endDate.toString(),
                endMinute = event.endTime?.minuteOfDay(),
                timeZone = event.timeZone.id,
                color = event.color.toLong(),
                taskId = event.taskId,
                recurrence = recurrence.frequency.name,
                repeatInterval = recurrence.interval.toLong(),
                repeatDays = days,
                repeatUntil = recurrence.until?.toString(),
                excludedDates = excluded,
                origin = event.origin.name,
                goalId = event.goalId,
                presence = event.presence.name,
                updatedAt = now,
                id = id,
            )
        }
        record(id)
        return id
    }

    private fun record(id: String) {
        val row = events.selectById(id).executeAsOne()
        outbox.record(
            ENTITY,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(row.toPayload()),
            PAYLOAD_VERSION,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val ENTITY = "calendar_event"

        /** 4 adds presence. */
        const val PAYLOAD_VERSION = 4L
        val json = Json { encodeDefaults = true }
    }
}

private fun LocalTime.minuteOfDay(): Long = (hour * 60 + minute).toLong()

private fun Long.toTime(): LocalTime = LocalTime((this / 60).toInt().coerceIn(0, 23), (this % 60).toInt())

internal fun Calendar_event.toDomain(zones: ZoneProvider): CalendarEvent =
    CalendarEvent(
        id = id,
        title = title,
        startDate = LocalDate.parse(start_date),
        startTime = start_minute?.toTime(),
        endDate = LocalDate.parse(end_date),
        endTime = end_minute?.toTime(),
        kind = EventKind.fromStorage(kind),
        timeZone = zoneOrDefault(time_zone, zones),
        notes = notes,
        location = location,
        color = color.toInt(),
        taskId = task_id,
        recurrence =
            Recurrence(
                frequency = Frequency.fromStorage(recurrence),
                interval = repeat_interval.toInt(),
                days = daysFromBits(repeat_days.toInt()),
                until = repeat_until?.let(LocalDate::parse),
            ),
        excludedDates =
            excluded_dates
                .split(',')
                .filter { it.isNotBlank() }
                .mapTo(mutableSetOf()) { LocalDate.parse(it) },
        origin = EventOrigin.fromStorage(origin),
        goalId = goal_id,
        presence = Presence.fromStorage(presence),
    )

/** A zone id from another device may be unknown here; the event then follows the local zone. */
private fun zoneOrDefault(
    id: String,
    zones: ZoneProvider,
): TimeZone =
    try {
        TimeZone.of(id)
    } catch (_: IllegalArgumentException) {
        zones.current()
    }

private fun Calendar_event.toPayload() =
    CalendarEventPayload(
        id,
        title,
        notes,
        location,
        kind,
        start_date,
        start_minute,
        end_date,
        end_minute,
        time_zone,
        color,
        task_id,
        recurrence,
        repeat_interval,
        repeat_days,
        repeat_until,
        excluded_dates,
        created_at,
        updated_at,
        deleted_at,
        version,
        origin,
        goal_id,
        presence,
    )

/** Versioned sync DTO (spec §15). */
@Serializable
private data class CalendarEventPayload(
    val id: String,
    val title: String,
    val notes: String,
    val location: String,
    val kind: String,
    val startDate: String,
    val startMinute: Long?,
    val endDate: String,
    val endMinute: Long?,
    val timeZone: String,
    val color: Long,
    val taskId: String?,
    val recurrence: String,
    val repeatInterval: Long,
    val repeatDays: Long,
    val repeatUntil: String?,
    val excludedDates: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val origin: String,
    val goalId: String?,
    val presence: String,
)
