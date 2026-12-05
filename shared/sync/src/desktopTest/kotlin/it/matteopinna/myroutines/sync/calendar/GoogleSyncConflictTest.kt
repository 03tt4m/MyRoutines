package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoogleSyncConflictTest : GoogleCalendarSyncFixture() {
    @Test
    fun keepingLocalConflictOrDeletingGoogleSourceDetachesWithoutDeletingInternalEvent() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            database.calendarEventQueries.updateFromGoogleImport(
                title = "Titolo locale",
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
            google.put("a", timed("Titolo Google", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"))
            sync.run()

            importSync.keepAppVersion("internal-a")

            assertNull(queries.selectGoogleEventImportByEvent("internal-a").executeAsOneOrNull())
            assertEquals(
                "Titolo locale",
                database.calendarEventQueries
                    .selectById("internal-a")
                    .executeAsOne()
                    .title,
            )

            google.put("b", timed("Palestra", "2026-11-29T18:00:00+01:00", "2026-11-29T19:00:00+01:00"))
            sync.run()
            trackInternalCopy("b", "Palestra")
            google.cancel("b")
            sync.run()

            assertNull(queries.selectGoogleEventImportByEvent("internal-b").executeAsOneOrNull())
            assertEquals(
                "Palestra",
                database.calendarEventQueries
                    .selectById("internal-b")
                    .executeAsOne()
                    .title,
            )
        }

    @Test
    fun expiredTokenDownloadsAgainAndDropsWhatIsGone() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            google.put("b", timed("Palestra", "2026-11-29T18:00:00Z", "2026-11-29T19:00:00Z"))
            sync.run()

            google.forget("b")
            google.expireTokens = true
            sync.run()

            assertNotNull(eventByTitle("Dentista"))
            assertNull(eventByTitle("Palestra"))
        }

    @Test
    fun localCreateGoesToGoogleAndGetsLinked() =
        runTest {
            sync.run()
            allowWriting()
            queries.insertEvent(
                "new",
                primaryId(),
                null,
                null,
                "Riunione",
                "",
                "",
                1_795_900_000_000,
                1_795_903_600_000,
                null,
                null,
                "Europe/Rome",
                1,
                null,
                0,
                1,
                null,
                "CREATE",
                clock.millis,
                clock.millis,
            )

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val row = assertNotNull(eventByTitle("Riunione"))
            assertNull(row.pending)
            val googleId = assertNotNull(row.google_id)
            val sent = assertNotNull(google.event(googleId))
            assertEquals("Europe/Rome", sent["start"]!!.jsonObject["timeZone"]!!.jsonPrimitive.content)
            assertEquals(1, queries.selectAllEventsForTest().executeAsList().size)
        }

    @Test
    fun editAgainstANewerGoogleVersionIsSetAside() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val row = assertNotNull(eventByTitle("Dentista"))
            google.put("a", timed("Dentista alle 12", "2026-11-28T12:00:00Z", "2026-11-28T13:00:00Z"))
            queries.updateLocal(
                "Dentista con Anna",
                "",
                "",
                row.start_at,
                row.end_at,
                null,
                null,
                null,
                "UPDATE",
                clock.millis + 1,
                row.id,
            )

            val report = sync.run()

            assertEquals(1, report.conflicts)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals("Dentista alle 12", after.title)
            assertNull(after.pending)
            val saved = Json.parseToJsonElement(assertNotNull(after.conflict)).jsonObject
            assertEquals("Dentista con Anna", saved["title"]!!.jsonPrimitive.content)
            assertEquals(ConflictReason.EDITED_ON_GOOGLE.name, saved["reason"]!!.jsonPrimitive.content)
        }

    @Test
    fun movedEventIsMovedOnGoogleThenForgetsWhereItWas() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val work = calendarId("work@group")
            queries.setCalendarOptions(0, 1, 1, "FULL", clock.millis, work)
            val row = assertNotNull(eventByTitle("Dentista"))

            queries.moveLocal(work, clock.millis + 1, row.id)
            val waiting = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(work, waiting.calendar_id)
            assertEquals(primaryId(), waiting.moved_from_calendar_id)

            val report = sync.run()

            assertEquals(listOf("a" to "work@group"), google.moves)
            assertEquals(1, report.uploaded)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(work, after.calendar_id)
            assertNull(after.moved_from_calendar_id)
            assertNull(after.pending)
        }

    @Test
    fun movingBackBeforeTheSyncCancelsTheMove() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            val row = assertNotNull(eventByTitle("Dentista"))
            val work = calendarId("work@group")

            queries.moveLocal(work, clock.millis + 1, row.id)
            queries.moveLocal(primaryId(), clock.millis + 2, row.id)

            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(primaryId(), after.calendar_id)
            assertNull(after.moved_from_calendar_id)
        }
}
