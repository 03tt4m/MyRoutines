package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SqlCalendarRepositoriesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val rome = TimeZone.of("Europe/Rome")
    private val clock =
        object : Clock {
            override fun now(): Instant = LocalDate(2026, 11, 2).atStartOfDayIn(rome)
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val events = SqlEventRepository(database, outbox, ids, clock, dispatchers)
    private val feed = SqlCalendarFeed(database, dispatchers)

    private val monday = LocalDate(2026, 11, 2)

    /** Every Monday from 2 November, 9:00 to 10:00. */
    private val weekly =
        CalendarEvent(
            id = "",
            title = "Lezione",
            startDate = monday,
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = rome,
            recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)),
        )

    private suspend fun save(event: CalendarEvent): String = assertIs<Outcome.Success<String>>(events.save(event)).value

    private suspend fun starts(from: LocalDate, to: LocalDate): List<Pair<String, LocalDate>> =
        events
            .observeBetween(from, to)
            .first()
            .flatMap { event -> event.occurrenceStarts(from, to).map { event.title to it } }
            .sortedBy { it.second }

    @Test
    fun savedEventComesBackAsItWasAndIsQueuedForSync() =
        runTest {
            val id = save(weekly.copy(location = " Aula 3 ", excludedDates = setOf(LocalDate(2026, 11, 9))))
            val stored = events.observe(id).first()!!
            assertEquals("Aula 3", stored.location)
            assertEquals(setOf(LocalDate(2026, 11, 9)), stored.excludedDates)
            assertEquals(setOf(DayOfWeek.MONDAY), stored.recurrence.days)
            assertEquals("Europe/Rome", stored.timeZone.id)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun editingOnlyOneOccurrenceDetachesIt() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val moved =
                weekly.copy(
                    title = "Recupero",
                    startDate = LocalDate(2026, 11, 10),
                    endDate = LocalDate(2026, 11, 10),
                )
            events.saveOccurrence(id, ninth, moved, EditScope.THIS)

            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Recupero" to LocalDate(2026, 11, 10),
                    "Lezione" to LocalDate(2026, 11, 16),
                ),
                starts(monday, LocalDate(2026, 11, 16)),
            )
        }

    @Test
    fun editingFromAnOccurrenceOnSplitsTheSeries() =
        runTest {
            val id = save(weekly)
            val sixteenth = LocalDate(2026, 11, 16)
            events.saveOccurrence(
                id,
                sixteenth,
                weekly.copy(title = "Nuovo orario", startDate = sixteenth, endDate = sixteenth),
                EditScope.FOLLOWING,
            )

            assertEquals(
                LocalDate(2026, 11, 15),
                events
                    .observe(id)
                    .first()!!
                    .recurrence.until,
            )
            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Lezione" to LocalDate(2026, 11, 9),
                    "Nuovo orario" to sixteenth,
                    "Nuovo orario" to LocalDate(2026, 11, 23),
                ),
                starts(monday, LocalDate(2026, 11, 23)),
            )
        }

    @Test
    fun editingAllFromALaterOccurrenceMovesTheWholeSeries() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val tuesday = LocalDate(2026, 11, 10)
            val edited =
                weekly.copy(
                    startDate = tuesday,
                    endDate = tuesday,
                    recurrence = weekly.recurrence.copy(days = setOf(DayOfWeek.TUESDAY)),
                )
            events.saveOccurrence(id, ninth, edited, EditScope.ALL)

            assertEquals(LocalDate(2026, 11, 3), events.observe(id).first()!!.startDate)
        }

    @Test
    fun deletingOneOccurrenceAndRestoringTheWholeEvent() =
        runTest {
            val id = save(weekly)
            events.delete(id, LocalDate(2026, 11, 9), EditScope.THIS)
            assertEquals(
                listOf(monday, LocalDate(2026, 11, 16)),
                starts(monday, LocalDate(2026, 11, 16)).map { it.second },
            )

            events.delete(id)
            assertNull(events.observe(id).first())
            events.restore(id)
            assertTrue(events.observe(id).first() != null)
        }

    @Test
    fun invalidEventIsNotSaved() =
        runTest {
            val outcome = events.save(weekly.copy(endTime = LocalTime(8, 0)))
            assertIs<Outcome.Failure>(outcome)
            assertEquals(0L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun feedShowsDeadlinesPlannedTasksAndRoutines() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t1",
                null,
                "Consegna",
                "",
                "TODO",
                0,
                0,
                "2026-11-04",
                1,
                "2026-11-03",
                null,
                0,
                null,
                now,
                now,
                null,
                null,
                "TARGET",
            )
            // Monday and Wednesday at 7:00.
            database.routineQueries.insert("r1", "Mattina", "MORNING", "", 5L, 7 * 60L, "STANDARD", 0, now, now)

            val items = feed.observe(monday, LocalDate(2026, 11, 8), rome).first()
            val deadline = items.single { it.type == ItemType.DEADLINE }
            assertEquals(LocalDate(2026, 11, 4), deadline.start.date)
            assertTrue(deadline.hardDeadline)
            assertEquals(LocalDate(2026, 11, 3), items.single { it.type == ItemType.PLANNED_TASK }.start.date)
            val routines = items.filter { it.type == ItemType.ROUTINE }
            assertEquals(listOf(monday, LocalDate(2026, 11, 4)), routines.map { it.start.date })
            assertEquals(LocalTime(7, 30), routines.first().end.time)
        }

    @Test
    fun replanningKeepsEarlierPlannerBlocksAndUserEvents() =
        runTest {
            fun block(task: String, from: Int, to: Int) =
                CalendarEvent(
                    id = "",
                    title = task,
                    startDate = monday,
                    startTime = LocalTime(from, 0),
                    endTime = LocalTime(to, 0),
                    kind = EventKind.BLOCK,
                    timeZone = rome,
                    taskId = task,
                )
            save(block("mine", 15, 16))
            events.replacePlannerBlocks(monday, 0, listOf(block("early", 9, 10), block("late", 14, 15)))
            events.replacePlannerBlocks(monday, 12 * 60, listOf(block("new", 13, 14)))

            val day = events.observeBetween(monday, monday).first()
            assertEquals(setOf("mine", "early", "new"), day.mapTo(mutableSetOf()) { it.title })
            assertEquals(EventOrigin.USER, day.single { it.title == "mine" }.origin)
            assertEquals(EventOrigin.PLANNER, day.single { it.title == "new" }.origin)
        }

    @Test
    fun plannerCandidatesSkipParentsAndTasksThatAreNotActionable() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String, state: String, parent: String? = null, tier: String = "TARGET") =
                database.taskQueries.insert(
                    id,
                    parent,
                    id,
                    "",
                    state,
                    0,
                    0,
                    null,
                    0,
                    null,
                    45,
                    0,
                    null,
                    now,
                    now,
                    null,
                    null,
                    tier,
                )
            insert("parent", "TODO")
            insert("child", "TODO", parent = "parent", tier = "ESSENTIAL")
            insert("waiting", "WAITING")
            insert("done", "COMPLETED")
            insert("alone", "IN_PROGRESS")
            val source = SqlPlannerSource(database, FakeSettings(), dispatchers)

            val candidates = source.observeCandidates().first().associateBy { it.id }
            assertEquals(setOf("child", "alone"), candidates.keys)
            assertEquals(PlanTier.ESSENTIAL, candidates.getValue("child").tier)
            assertTrue(candidates.getValue("alone").inProgress)
            assertEquals(45, candidates.getValue("alone").estimateMinutes)
        }

    @Test
    fun profilesAndAvailabilityHaveDefaultsAndCanChange() =
        runTest {
            val source = SqlPlannerSource(database, FakeSettings(), dispatchers)
            assertEquals(DayProfile.NORMAL, source.observeProfile(monday).first())
            assertEquals(DayProfile.STUDY.defaults, source.observeAvailability(DayProfile.STUDY).first())

            source.setProfile(monday, DayProfile.STUDY)
            val shorter = DayProfile.STUDY.defaults.copy(end = LocalTime(17, 0))
            source.setAvailability(DayProfile.STUDY, shorter)
            assertEquals(DayProfile.STUDY, source.observeProfile(monday).first())
            assertEquals(shorter, source.observeAvailability(DayProfile.STUDY).first())
        }
}

private class FakeSettings : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
}
