package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoogleCalendarSyncTest : GoogleCalendarSyncFixture() {
    @Test
    fun aTokenWithoutTheCalendarScopesAsksToConnectAgain() =
        runTest {
            google.missingScope = true

            assertFailsWith<CloudException.SignedOut> { sync.run() }
        }

    @Test
    fun firstPassListsCalendarsAndDownloadsTheSelectedOnes() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))

            val report = sync.run()

            val calendars = queries.selectCalendars().executeAsList()
            assertEquals(2, calendars.size)
            val primary = calendars.first { it.is_primary == 1L }
            assertEquals(1L, primary.selected)
            assertEquals(0L, primary.writable)
            val holidays = calendars.first { it.is_primary == 0L }
            assertEquals(0L, holidays.selected)
            assertEquals(0L, holidays.writable)
            assertNotNull(primary.sync_token)
            assertEquals(1, report.downloaded)
            val event = assertNotNull(eventByTitle("Dentista"))
            assertEquals(1_795_856_400_000, event.start_at)
            assertEquals("a", event.google_id)
        }

    @Test
    fun incrementalPassAppliesChangesAndDeletions() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            google.put("b", timed("Palestra", "2026-11-29T18:00:00Z", "2026-11-29T19:00:00Z"))
            sync.run()

            google.put("a", timed("Dentista (spostato)", "2026-11-28T15:00:00Z", "2026-11-28T16:00:00Z"))
            google.cancel("b")
            sync.run()

            assertNotNull(eventByTitle("Dentista (spostato)"))
            assertNull(eventByTitle("Palestra"))
        }

    @Test
    fun changedGoogleOccurrenceUpdatesUntouchedImportAndQueuesItsInternalEvent() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")

            google.put("a", timed("Dentista spostato", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"))
            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista spostato", event.title)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
            val imported = queries.selectGoogleEventImportByEvent("internal-a").executeAsOne()
            assertEquals("Dentista spostato", imported.source_title)
            assertNull(imported.conflict_title)
        }

    @Test
    fun changedGoogleTimeZonePreservesItsWallClockTime() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            google.put(
                "a",
                timed(
                    "Dentista",
                    "2026-11-28T15:00:00-05:00",
                    "2026-11-28T16:00:00-05:00",
                    "America/New_York",
                ),
            )

            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("America/New_York", event.time_zone)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
        }

    @Test
    fun pushConflictStillRefreshesImportedCopyWhenGoogleCacheAlreadyHasTheNewVersion() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            allowWriting()
            val cached = assertNotNull(eventByTitle("Dentista"))
            queries.updateLocal(
                "Titolo locale in coda",
                cached.notes,
                cached.location,
                cached.start_at,
                cached.end_at,
                cached.start_date,
                cached.end_date,
                cached.time_zone,
                "UPDATE",
                clock.millis + 1,
                cached.id,
            )
            google.put(
                "a",
                timed("Dentista aggiornato su Google", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"),
            )

            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista aggiornato su Google", event.title)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
            assertEquals(
                "Dentista aggiornato su Google",
                queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().source_title,
            )
        }

    @Test
    fun concurrentLocalAndGoogleEditsAreShownAsConflictAndCanTakeGoogleVersion() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            database.calendarEventQueries.updateFromGoogleImport(
                title = "Dentista modificato in app",
                notes = "",
                location = "",
                start_date = "2026-11-28",
                start_minute = 600,
                end_date = "2026-11-28",
                end_minute = 660,
                time_zone = "Europe/Rome",
                updated_at = clock.millis + 1,
                id = "internal-a",
            )

            google.put(
                "a",
                timed(
                    "Dentista aggiornato su Google",
                    "2026-11-28T15:00:00+01:00",
                    "2026-11-28T16:00:00+01:00",
                ),
            )
            sync.run()

            assertEquals(
                "Dentista modificato in app",
                database.calendarEventQueries
                    .selectById("internal-a")
                    .executeAsOne()
                    .title,
            )
            assertEquals(
                "Dentista aggiornato su Google",
                queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().conflict_title,
            )
            assertEquals(1, queries.selectGoogleEventImportConflicts().executeAsList().size)

            importSync.useGoogleVersion("internal-a")

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista aggiornato su Google", event.title)
            assertEquals(900L, event.start_minute)
            assertNull(queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().conflict_title)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
        }
}
