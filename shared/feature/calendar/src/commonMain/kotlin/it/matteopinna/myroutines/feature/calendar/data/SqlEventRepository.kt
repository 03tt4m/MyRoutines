package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

internal class SqlEventRepository private constructor(
    private val database: MyRoutinesDatabase,
    private val rows: EventRows,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val goalBlocks: GoalBlockLogger,
    imports: GoogleEventImportRepository,
    private val aliases: PlaceAliases?,
) : EventRepository,
    GoogleEventImportRepository by imports {
    constructor(
        database: MyRoutinesDatabase,
        outbox: SyncOutbox,
        ids: IdGenerator,
        clock: Clock,
        zones: ZoneProvider,
        dispatchers: AppDispatchers,
        ledger: ActivityLedger,
        aliases: PlaceAliases? = null,
    ) : this(database, EventRows(database, outbox, ids), ids, clock, zones, dispatchers, ledger, aliases)

    private constructor(
        database: MyRoutinesDatabase,
        rows: EventRows,
        ids: IdGenerator,
        clock: Clock,
        zones: ZoneProvider,
        dispatchers: AppDispatchers,
        ledger: ActivityLedger,
        aliases: PlaceAliases?,
    ) : this(
        database,
        rows,
        clock,
        zones,
        dispatchers,
        GoalBlockLogger(database, ledger, zones),
        SqlGoogleEventImports(database, rows, ids, clock, dispatchers),
        aliases,
    )

    private val events = rows.events
    private val seriesEdits = EventSeriesEdits(database, rows, zones)

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<CalendarEvent>> =
        events
            .selectInRange(from = from.toString(), to = to.toString())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain(zones) } }
            .eventsAtSavedPlaces(aliases)

    override fun observe(id: String): Flow<CalendarEvent?> =
        events
            .selectById(id)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { row -> row?.takeIf { it.deleted_at == null }?.toDomain(zones) }

    override suspend fun save(event: CalendarEvent): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { rows.put(event, now()) }
    }

    override suspend fun saveOccurrence(
        seriesId: String,
        occurrence: LocalDate,
        edited: CalendarEvent,
        scope: EditScope,
    ): Outcome<String> {
        edited.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { seriesEdits.save(seriesId, occurrence, edited, scope, now()) }
    }

    override suspend fun delete(id: String, occurrence: LocalDate?, scope: EditScope): Outcome<Unit> =
        database.write(dispatchers) { seriesEdits.delete(id, occurrence, scope, now()) }

    override suspend fun restore(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            events.restore(updatedAt = now(), id = id)
            rows.record(id)
        }

    override suspend fun replacePlannerBlocks(
        day: LocalDate,
        fromMinute: Int,
        blocks: List<CalendarEvent>,
    ): Outcome<Unit> {
        blocks.firstNotNullOfOrNull { it.validate() }?.let { return Outcome.Failure(it) }
        // The same block written by two devices is one row: its id comes from the day and the block (E-A9-1).
        val wanted = blocks.associateBy { PlannerBlockIds.of(day, it) }
        return database.write(dispatchers) {
            val now = now()
            events
                .selectPlannerBlocks(day.toString())
                .executeAsList()
                .filter { (it.start_minute ?: 0L) >= fromMinute && it.id !in wanted }
                .forEach { old ->
                    events.setDeleted(deletedAt = now, updatedAt = now, id = old.id)
                    rows.record(old.id)
                }
            wanted.forEach { (id, block) ->
                if (events.selectById(id).executeAsOneOrNull()?.deleted_at != null) events.restore(now, id)
                rows.put(block.copy(id = id, origin = EventOrigin.PLANNER), now, idIfNew = id)
            }
        }
    }

    override suspend fun logGoalBlock(id: String, occurrence: LocalDate): Outcome<Unit> =
        database.write(dispatchers) { goalBlocks.log(id, occurrence) }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
