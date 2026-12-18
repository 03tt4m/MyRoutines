package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The answer to the creation of an event is lost: the next pass must not create a second one. */
class GoogleLostAnswerTest : GoogleCalendarSyncFixture() {
    private fun insertPendingCreate(id: String, title: String) {
        queries.insertEvent(
            id,
            primaryId(),
            null,
            null,
            title,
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
    }

    @Test
    fun theSameEventIsNotCreatedTwiceWhenGoogleAlreadyHasIt() =
        runTest {
            sync.run()
            allowWriting()
            insertPendingCreate("new", "Riunione")
            // What the lost request had already created on Google, under the id chosen before sending.
            google.put(
                NewEventIds.forRow("new"),
                timed("Riunione", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"),
            )

            sync.run()
            sync.run()

            val rows = queries.selectAllEventsForTest().executeAsList().filter { it.title == "Riunione" }
            assertEquals(1, rows.size)
            assertEquals(NewEventIds.forRow("new"), rows.single().google_id)
            assertNull(rows.single().pending)
            assertNotNull(google.event(NewEventIds.forRow("new")))
        }

    @Test
    fun aNewEventIsSentWithTheIdChosenBeforeTheRequest() =
        runTest {
            sync.run()
            allowWriting()
            insertPendingCreate("new", "Riunione")

            sync.run()

            assertEquals(NewEventIds.forRow("new"), assertNotNull(eventByTitle("Riunione")).google_id)
        }

    @Test
    fun theIdOnlyUsesWhatGoogleAccepts() {
        val id = NewEventIds.forRow("019A-BCDE-zz")

        assertEquals(true, id.all { it in '0'..'9' || it in 'a'..'v' })
        assertEquals(false, EventCopies.isCopy(id))
        assertEquals(true, id.length >= 5)
    }
}
