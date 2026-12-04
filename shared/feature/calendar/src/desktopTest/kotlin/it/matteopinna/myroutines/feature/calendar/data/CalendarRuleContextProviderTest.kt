package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.DependencyBlocker
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventDays
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class CalendarRuleContextProviderTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val rome = TimeZone.of("Europe/Rome")
    private val monday = LocalDate(2026, 11, 2)
    private val clock =
        object : Clock {
            override fun now(): Instant = monday.atStartOfDayIn(rome)
        }
    private val dispatchers = AppDispatchers(Dispatchers.IO, Dispatchers.IO, Dispatchers.IO)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )
    private val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }
    private val settings = MemorySettings()
    private val planner =
        SqlPlannerSource(
            database,
            settings,
            dispatchers,
            TaskSync(database, outbox, clock),
            object : DependencyBlocker {
                override fun observeBlocked() = flowOf(emptySet<String>())
            },
        )

    private fun event(title: String, start: LocalDate) =
        CalendarEvent(
            id = "",
            title = title,
            startDate = start,
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = rome,
        )

    @Test
    fun aWeeklySeriesCountsOnEveryOccurrenceNotOnlyOnItsFirstDay() {
        val weekly =
            event(
                "Lezione",
                monday,
            ).copy(recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)))
        val days = EventDays.of(listOf(weekly), emptyList(), monday, LocalDate(2026, 11, 22))
        assertEquals(setOf(monday, LocalDate(2026, 11, 9), LocalDate(2026, 11, 16)), days)
    }

    @Test
    fun aMultiDayEventCountsOnEveryDayItTouchesAndPlannerBlocksDoNot() {
        val trip =
            CalendarEvent(
                id = "a",
                title = "Viaggio",
                startDate = monday,
                endDate = LocalDate(2026, 11, 4),
                timeZone = TimeZone.currentSystemDefault(),
            )
        val block = event("Blocco", LocalDate(2026, 11, 6)).copy(origin = EventOrigin.PLANNER)
        val days = EventDays.of(listOf(trip, block), emptyList(), monday, LocalDate(2026, 11, 8))
        assertEquals(setOf(monday, LocalDate(2026, 11, 3), LocalDate(2026, 11, 4)), days)
    }

    @Test
    fun providerReadsEventDaysAndTheDayPlaces() =
        runBlocking {
            assertIs<Outcome.Success<String>>(events.save(event("Riunione", LocalDate(2026, 11, 5))))
            planner.setSituation(monday, DaySituation(null, setOf(WorkContext.GYM)))
            val provider =
                CalendarRuleContextProvider(events, google, settings, clock, { rome }, dispatchers)
            withTimeout(5_000) {
                provider.snapshots.first { it.day == monday && LocalDate(2026, 11, 5) in it.eventDays }
            }
            assertTrue(LocalDate(2026, 11, 5) in provider.calendarDays())
            assertTrue(LocalDate(2026, 11, 3) !in provider.calendarDays())
            assertEquals(setOf(WorkContext.GYM.name), provider.places())
        }
}

private class MemorySettings : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
}
