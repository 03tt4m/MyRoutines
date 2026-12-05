package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

abstract class SqlCalendarRepositoriesFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val rome = TimeZone.of("Europe/Rome")

    internal val clock =
        object : Clock {
            override fun now(): Instant = LocalDate(2026, 11, 2).atStartOfDayIn(rome)
        }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )

    internal val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }

    internal val feed = SqlCalendarFeed(database, dispatchers, google, clock)

    internal val monday = LocalDate(2026, 11, 2)

    /** Every Monday from 2 November, 9:00 to 10:00. */
    internal val weekly =
        CalendarEvent(
            id = "",
            title = "Lezione",
            startDate = monday,
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = rome,
            recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)),
        )

    internal suspend fun save(event: CalendarEvent): String =
        assertIs<Outcome.Success<String>>(
            events.save(event),
        ).value

    internal suspend fun starts(from: LocalDate, to: LocalDate): List<Pair<String, LocalDate>> =
        events
            .observeBetween(from, to)
            .first()
            .flatMap { event -> event.occurrenceStarts(from, to).map { event.title to it } }
            .sortedBy { it.second }
}

internal const val MINUTE_MS = 60_000L

internal const val HOUR_MS = 60 * MINUTE_MS
