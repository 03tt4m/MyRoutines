package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.time.Clock
import kotlin.time.Instant

abstract class SqlGoogleEventRepositoryFixture {
    internal val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val rome = TimeZone.of("Europe/Rome")

    internal val day = LocalDate(2026, 12, 1)

    internal val clock =
        object : Clock {
            override fun now(): Instant = day.atStartOfDayIn(rome)
        }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val repository =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }

    internal val queries = database.googleCalendarQueries

    internal fun calendar(id: String, privacy: String = "FULL", writable: Long = 1, inPlanner: Long = 1) {
        queries.insertCalendar(id, "g-$id", "Calendario $id", 0xFF4285F4, "owner", 0, 1, writable, 0, 0)
        queries.setCalendarOptions(1, writable, inPlanner, privacy, 0, id)
    }

    internal fun remote(
        id: String,
        calendar: String,
        title: String,
        startAt: Long,
        endAt: Long,
        dates: Pair<String, String>? = null,
        busy: Long = 1,
        recurringId: String? = null,
    ) = queries.insertEvent(
        id,
        calendar,
        "g-$id",
        "\"1\"",
        title,
        "note",
        "Via Roma",
        startAt,
        endAt,
        dates?.first,
        dates?.second,
        "Europe/Rome",
        busy,
        recurringId,
        0,
        1,
        null,
        null,
        0,
        0,
    )

    internal fun at(hour: Int) =
        kotlinx.datetime.LocalDateTime(day, LocalTime(hour, 0)).let {
            it.date.atStartOfDayIn(rome).toEpochMilliseconds() + hour * 3_600_000L
        }

    internal companion object {
        const val WEEK = 7 * 24 * 3_600_000L
    }
}
