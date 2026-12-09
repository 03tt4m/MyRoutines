package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val OWNER = "calendar-owner@example.com"
private const val EVENT = "commitment-1"
private const val TASK = "task-1"

class ConvertedCommitmentsTest : GoogleCalendarSyncFixture() {
    private val commitments = ConvertedCommitments(database, outbox, clock, SystemZoneProvider)

    @Test
    fun theEventFollowsTheTaskAcrossMidnightAndIsSentOnce() {
        convert(day = "2026-11-30", minute = 23 * 60 + 30)

        commitments.apply()

        val moved = event()
        assertEquals(millis("2026-11-30T23:30"), moved.start_at)
        assertEquals(millis("2026-12-01T00:30"), moved.end_at)
        assertEquals(GoogleCalendarSync.PENDING_UPDATE, moved.pending)

        // Once sent, an unchanged task asks nothing more.
        queries.setPending(pending = null, updated_at = clock.millis, id = moved.id)
        commitments.apply()
        assertNull(event().pending)
    }

    @Test
    fun aTaskWithoutItsTimeRemovesTheEventAndBecomesAnOrdinaryTask() {
        convert(day = "2026-11-30", minute = 600)
        commitments.apply()

        database.taskQueries.setPlannedDate(null, clock.millis, TASK)
        commitments.apply()

        assertEquals(GoogleCalendarSync.PENDING_DELETE, event().pending)
        assertNull(
            database.taskQueries
                .selectById(TASK)
                .executeAsOne()
                .origin_event,
        )
    }

    @Test
    fun aDeletedTaskRemovesTheEvent() {
        convert(day = "2026-11-30", minute = 600)

        database.taskQueries.setDeleted(clock.millis, clock.millis, TASK)
        commitments.apply()

        assertEquals(GoogleCalendarSync.PENDING_DELETE, event().pending)
    }

    @Test
    fun aReadOnlyCalendarIsLeftAlone() {
        convert(day = "2026-11-30", minute = 600, writable = false)

        commitments.apply()

        assertNull(event().pending)
        assertNotNull(
            database.taskQueries
                .selectById(TASK)
                .executeAsOne()
                .origin_event,
        )
    }

    @Test
    fun aChangeMadeOnGoogleGoesIntoTheTask() {
        convert(day = "2026-11-28", minute = 600)
        commitments.apply()
        assertNull(event().pending)

        // Someone moves the commitment to 15:00 and renames it on Google; the task has not changed.
        val moved = millis("2026-11-28T15:00")
        queries.updateLocal(
            "Dentista (sposta)",
            "",
            "",
            moved,
            moved + 3_600_000,
            null,
            null,
            "Europe/Rome",
            null,
            clock.millis,
            "e1",
        )
        commitments.apply()

        val task = database.taskQueries.selectById(TASK).executeAsOne()
        assertEquals("Dentista (sposta)", task.title)
        assertEquals(15L * 60, task.planned_minute)
        assertNull(event().pending)
    }

    @Test
    fun whenBothChangedTheAppWins() {
        convert(day = "2026-11-28", minute = 600)
        commitments.apply()
        val moved = millis("2026-11-28T15:00")
        queries.updateLocal(
            "Altro",
            "",
            "",
            moved,
            moved + 3_600_000,
            null,
            null,
            "Europe/Rome",
            null,
            clock.millis,
            "e1",
        )
        database.taskQueries.planAt("2026-11-28", 11 * 60L, clock.millis, TASK)

        commitments.apply()

        assertEquals(millis("2026-11-28T11:00"), event().start_at)
        assertEquals(GoogleCalendarSync.PENDING_UPDATE, event().pending)
    }

    @Test
    fun guestsAddedLaterAreLeftAloneButConfirmedOnesFollow() {
        convert(day = "2026-11-30", minute = 600, guests = 2)
        commitments.apply()
        assertNull(event().pending)

        database.googleCopyQueries.upsertCopy("task:$TASK", OWNER, "g|earlier", clock.millis)
        commitments.apply()
        assertEquals(GoogleCalendarSync.PENDING_UPDATE, event().pending)
    }

    private fun event() = queries.selectAllEventsForTest().executeAsList().single()

    private fun millis(local: String) =
        LocalDateTime.parse(local).toInstant(SystemZoneProvider.current()).toEpochMilliseconds()

    private fun convert(day: String, minute: Int, writable: Boolean = true, guests: Int = 0) {
        val role = if (writable) "owner" else "reader"
        queries.insertCalendar("cal", OWNER, "Mio", 0, role, 1, 1, if (writable) 1 else 0, clock.millis, clock.millis)
        val start = millis("2026-11-28T10:00")
        queries.insertEvent(
            "e1",
            "cal",
            EVENT,
            "etag",
            "Dentista",
            "",
            "",
            start,
            start + 3_600_000,
            null,
            null,
            "Europe/Rome",
            1,
            null,
            guests.toLong(),
            1,
            null,
            null,
            clock.millis,
            clock.millis,
        )
        database.taskQueries.insert(
            TASK,
            null,
            "Dentista",
            "",
            "TODO",
            0,
            0,
            null,
            0,
            day,
            60,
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
        database.taskQueries.setKind("TIMED", minute.toLong(), null, 0, TASK)
        database.taskQueries.setOrigin(
            ProjectCalendarEventReference.google(OWNER, EVENT).encode(),
            clock.millis,
            TASK,
        )
    }
}
