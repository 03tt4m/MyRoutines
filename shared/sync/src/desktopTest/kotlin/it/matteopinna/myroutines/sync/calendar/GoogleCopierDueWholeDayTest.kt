package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val CALENDAR = "calendar-owner@example.com"
private const val DAY_MS = 24 * 60 * 60 * 1000L

class GoogleCopierDueWholeDayTest : GoogleCopierFixture() {
    private fun dueTask(due: String?, minute: Long?, state: String = "TODO") {
        database.taskQueries.insert(
            eventId,
            null,
            "Bolletta",
            "",
            state,
            0,
            0,
            due,
            0,
            "2026-11-30",
            30,
            0,
            null,
            clock.millis,
            clock.millis,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        database.taskQueries.setKind("TIMED", minute, null, 0, eventId)
    }

    private suspend fun liveCopiesAfterTheDay(): Int {
        calendar(CALENDAR)
        enable(CALENDAR)
        assertEquals(1, copier.run().copied)
        clock.millis += 15 * DAY_MS
        copier.run()
        return database.googleCopyQueries
            .selectLiveCopies()
            .executeAsList()
            .size
    }

    @Test
    fun anOpenWholeDayCopyDueThatDayLeavesCalendarOnceThePlannedDayIsOver() =
        runTest {
            dueTask("2026-11-30", null)

            assertEquals(0, liveCopiesAfterTheDay())
        }

    @Test
    fun aCopyWithATimeStaysAsHistory() =
        runTest {
            dueTask("2026-11-30", 540)

            assertEquals(1, liveCopiesAfterTheDay())
        }

    @Test
    fun aDeadlineOnAnotherDayKeepsTheWholeDayCopy() =
        runTest {
            dueTask("2026-12-20", null)

            assertEquals(1, liveCopiesAfterTheDay())
        }

    @Test
    fun aCompletedWholeDayCopyStays() =
        runTest {
            dueTask("2026-11-30", null, state = "COMPLETED")

            assertEquals(1, liveCopiesAfterTheDay())
        }

    @Test
    fun completingItLaterOnTasksDoesNotBringTheCopyBack() =
        runTest {
            dueTask("2026-11-30", null)
            assertEquals(0, liveCopiesAfterTheDay())
            val before = google.log.size

            database.taskQueries.updateState("COMPLETED", clock.millis, clock.millis, eventId)
            copier.run()

            assertEquals(
                0,
                database.googleCopyQueries
                    .selectLiveCopies()
                    .executeAsList()
                    .size,
            )
            assertEquals(before, google.log.size)
        }
}
