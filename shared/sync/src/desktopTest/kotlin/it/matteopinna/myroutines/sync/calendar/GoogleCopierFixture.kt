package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.TaskSeriesCalendar
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.util.Properties

abstract class GoogleCopierFixture {
    internal val clock = TestClock(millis = 1_795_000_000_000)

    internal val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema),
        )

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val google = CopyGoogle()

    internal val settings = MemoryStore()

    internal val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }

    /** The repeating tasks the copier sees, set by the tests. */
    internal var series = emptyList<CalendarSeries>()

    internal val copier =
        GoogleCopier(
            database,
            GoogleCalendarApi(google.client, tokens),
            outbox,
            settings,
            DeviceDescription("Pixel", "Android 16"),
            clock,
            SystemZoneProvider,
            TaskSeriesCalendar { series },
        )

    internal val eventId = "0193a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b"

    internal val googleId = "mr0193a1b2c3d47e5f8a9b0c1d2e3f4a5b"

    internal fun calendar(googleId: String, role: String = "owner") =
        database.googleCalendarQueries.insertCalendar("c-$googleId", googleId, googleId, 0, role, 0, 1, 0, 0, 0)

    internal fun event(
        id: String = eventId,
        title: String = "Lezione",
        kind: String = "EVENT",
        taskId: String? = null,
    ) =
        database.calendarEventQueries.insert(
            id,
            title,
            "",
            "Aula 3",
            kind,
            "2026-11-30",
            540,
            "2026-11-30",
            600,
            "Europe/Rome",
            0,
            taskId,
            "WEEKLY",
            1,
            1 or 4,
            "2026-12-31",
            "2026-12-07",
            0,
            0,
            "USER",
            null,
            "PRESENT",
        )

    internal suspend fun enable(calendarId: String) = settings.put(CopySettings.CALENDAR, calendarId)

    internal fun routine(
        id: String,
        days: Long,
        unit: String = "WEEK",
        interval: Long = 1,
        anchor: String? = null,
        excluded: String = "",
        history: String = "",
    ) {
        database.routineQueries.insert(
            id,
            "Mattina",
            "MORNING",
            "",
            days,
            7 * 60L,
            "STANDARD",
            0,
            0,
            0,
            unit,
            interval,
            anchor,
            excluded,
            "STEPS",
            null,
            null,
            0,
            "ALL",
            "",
            null,
            "",
            "",
            "",
            history,
        )
        database.routineStepQueries.insert("s-$id", id, "Doccia", 0, "MANDATORY", 15, 7, 0, 0, 0, null, "")
    }

    internal fun rules(calendarId: String, id: String) =
        google.events
            .getValue(calendarId to EventCopies.googleId(id))["recurrence"]!!
            .jsonArray
            .map { it.jsonPrimitive.content }
}
