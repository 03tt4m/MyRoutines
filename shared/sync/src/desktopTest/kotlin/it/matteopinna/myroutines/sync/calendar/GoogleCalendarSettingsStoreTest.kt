package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class GoogleCalendarSettingsStoreTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(NOW)
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val store = GoogleCalendarSettingsStore(database, dispatchers, clock)
    private val queries = database.googleCalendarQueries

    private fun calendar() = queries.insertCalendar("cal", "g-cal", "Lavoro", 0L, "owner", 1, 1, 1, NOW, NOW)

    private fun event(id: String, googleId: String?, pending: String?) =
        queries.insertEvent(
            id,
            "cal",
            googleId,
            null,
            "Riunione",
            "",
            "",
            NOW,
            NOW + HOUR,
            null,
            null,
            "Europe/Rome",
            1,
            null,
            0,
            1,
            null,
            pending,
            NOW,
            NOW,
        )

    @Test
    fun applyMinePutsTheSetAsideVersionBackAsAnUpdate() =
        runTest {
            calendar()
            event("e1", "g-1", null)
            queries.setConflict(
                """{"reason":"EDITED_ON_GOOGLE","title":"Riunione spostata","startAt":$NOW,"endAt":${NOW + 2 * HOUR}}""",
                "e1",
            )
            assertEquals(
                ConflictReason.EDITED_ON_GOOGLE,
                store
                    .observeConflicts()
                    .first()
                    .single()
                    .reason,
            )

            store.applyMine("e1")

            val row = queries.selectGoogleEvent("e1").executeAsOne()
            assertEquals("Riunione spostata", row.title)
            assertEquals(GoogleCalendarSync.PENDING_UPDATE, row.pending)
            assertEquals(NOW + 2 * HOUR, row.end_at)
            assertNull(row.conflict)
        }

    @Test
    fun discardDropsAVersionThatOnlyExistsHere() =
        runTest {
            calendar()
            event("local", null, null)
            queries.setConflict("""{"reason":"DELETED_ON_GOOGLE"}""", "local")
            event("kept", "g-2", null)
            queries.setConflict("""{"reason":"EDITED_ON_GOOGLE"}""", "kept")

            store.discard("local")
            store.discard("kept")

            assertNull(queries.selectGoogleEvent("local").executeAsOneOrNull())
            assertNull(queries.selectGoogleEvent("kept").executeAsOne().conflict)
        }

    @Test
    fun optionsAreStoredPerCalendar() =
        runTest {
            calendar()
            store.setOptions(
                "cal",
                selected = true,
                writable = false,
                inPlanner = false,
                privacy = CalendarPrivacy.BUSY,
            )
            val row = store.observeCalendars().first().single()
            assertEquals(0L, row.writable)
            assertEquals(CalendarPrivacy.BUSY.name, row.privacy)
        }

    private companion object {
        const val NOW = 1_764_000_000_000L
        const val HOUR = 3_600_000L
    }
}
