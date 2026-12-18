package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.SystemZoneProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class RestoredCommitmentsTest : GoogleCalendarSyncFixture() {
    private val restored = RestoredCommitments(database, GoogleCalendarApi(google.client, tokens), SystemZoneProvider)

    @Test
    fun onlyWhatWasAskedIsRestored() =
        runTest {
            trash()

            restored.run()

            assertEquals(
                1,
                database.googleTrashQueries
                    .selectAll()
                    .executeAsList()
                    .size,
            )
        }

    @Test
    fun anEventGoneForGoodIsCreatedAnew() =
        runTest {
            trash()
            database.googleTrashQueries.askRestore("t1")

            restored.run()

            assertEquals(
                0,
                database.googleTrashQueries
                    .selectAll()
                    .executeAsList()
                    .size,
            )
            assertNotNull(google.event(NewEventIds.forRow("t1")))
        }

    @Test
    fun aCancelledEventStillThereIsConfirmedAgain() =
        runTest {
            google.put("gone1", emptyMap())
            google.cancel("gone1")
            trash()
            database.googleTrashQueries.askRestore("t1")

            restored.run()

            assertEquals(
                "confirmed",
                google
                    .event("gone1")
                    ?.get("status")
                    ?.jsonPrimitive
                    ?.content,
            )
        }

    private fun trash() =
        database.googleTrashQueries.insert(
            "t1",
            "calendar-owner@example.com",
            "gone1",
            "Dentista",
            "",
            "",
            1_795_000_000_000,
            1_795_003_600_000,
            null,
            null,
            "Europe/Rome",
            0,
            clock.millis,
        )
}
