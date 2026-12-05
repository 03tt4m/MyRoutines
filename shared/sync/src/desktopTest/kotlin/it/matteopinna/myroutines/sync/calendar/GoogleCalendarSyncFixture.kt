package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.serialization.json.put
import java.util.Properties

abstract class GoogleCalendarSyncFixture {
    internal val google = FakeGoogle()

    internal val clock = TestClock(millis = 1_795_000_000_000) // November 2026

    internal var nextId = 0

    internal val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )

    internal val ids =
        object : IdGenerator {
            override fun newId() = "local-${++nextId}"
        }

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val importSync = GoogleEventImportSync(database, outbox, clock, SystemZoneProvider)

    internal val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }

    internal val sync =
        GoogleCalendarSync(
            database,
            GoogleCalendarApi(google.client, tokens),
            ids,
            clock,
            SystemZoneProvider,
            importSync = importSync,
        )

    internal val queries = database.googleCalendarQueries

    internal fun primaryId() =
        queries
            .selectCalendars()
            .executeAsList()
            .first { it.is_primary == 1L }
            .id

    /** The user lets the app write to the primary calendar (off by default). */
    internal fun allowWriting() = queries.setCalendarOptions(1, 1, 1, "FULL", clock.millis, primaryId())

    internal fun eventByTitle(title: String) =
        queries.selectAllEventsForTest().executeAsList().firstOrNull { it.title == title }

    internal fun trackInternalCopy(googleId: String, title: String = "Dentista") {
        val eventId = "internal-$googleId"
        database.calendarEventQueries.insert(
            id = eventId,
            title = title,
            notes = "",
            location = "",
            kind = "EVENT",
            start_date = "2026-11-28",
            start_minute = 600,
            end_date = "2026-11-28",
            end_minute = 660,
            time_zone = "Europe/Rome",
            color = 0,
            task_id = null,
            recurrence = "NONE",
            repeat_interval = 1,
            repeat_days = 0,
            repeat_until = null,
            excluded_dates = "",
            created_at = clock.millis,
            updated_at = clock.millis,
            origin = "USER",
            goal_id = null,
            presence = "PRESENT",
        )
        queries.insertGoogleEventImport(
            id = "import-$googleId",
            calendar_event_id = eventId,
            google_calendar_id = "calendar-owner@example.com",
            google_event_id = googleId,
            source_title = title,
            source_notes = "",
            source_location = "",
            source_start_date = "2026-11-28",
            source_start_minute = 600,
            source_end_date = "2026-11-28",
            source_end_minute = 660,
            source_time_zone = "Europe/Rome",
            created_at = clock.millis,
            updated_at = clock.millis,
        )
    }

    internal fun calendarId(googleId: String) =
        queries
            .selectCalendars()
            .executeAsList()
            .first { it.google_id == googleId }
            .id

    internal fun occurrenceOf(googleId: String) =
        queries.selectAllEventsForTest().executeAsList().first { it.google_id == googleId }
}
