package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChainStepTest {
    private val day = LocalDate(2026, 12, 15)

    private fun event(
        id: String,
        from: Int,
        to: Int,
        kind: EventKind = EventKind.EVENT,
        date: LocalDate = day,
    ) = CalendarEvent(
        id = id,
        title = id,
        startDate = date,
        startTime = LocalTime(from / 60, from % 60),
        endDate = date,
        endTime = LocalTime(to / 60, to % 60),
        kind = kind,
        timeZone = TimeZone.of("Europe/Rome"),
    )

    @Test
    fun theOverlappedOnesFollowOneAfterTheOther() {
        val lengthened = event("a", 9 * 60, 11 * 60)
        val others = listOf(event("b", 10 * 60, 11 * 60), event("c", 11 * 60, 12 * 60), event("d", 14 * 60, 15 * 60))

        val steps = chainAfter(lengthened, others)

        assertEquals(listOf("b", "c"), steps.map { it.after.id })
        assertEquals(LocalTime(11, 0), steps[0].after.startTime)
        assertEquals(LocalTime(12, 0), steps[0].after.endTime)
        assertEquals(LocalTime(12, 0), steps[1].after.startTime)
        assertEquals(LocalTime(13, 0), steps[1].after.endTime)
    }

    @Test
    fun nothingMovesWhenThereIsNoOverlap() {
        val lengthened = event("a", 9 * 60, 10 * 60)
        assertTrue(chainAfter(lengthened, listOf(event("b", 10 * 60, 11 * 60))).isEmpty())
    }

    @Test
    fun tripsAndOtherDaysStayPut() {
        val lengthened = event("a", 9 * 60, 11 * 60)
        val others =
            listOf(
                event("t", 10 * 60, 10 * 60 + 30, kind = EventKind.TRAVEL),
                event("n", 10 * 60, 11 * 60, date = LocalDate(2026, 12, 16)),
            )
        assertTrue(chainAfter(lengthened, others).isEmpty())
    }

    @Test
    fun theChainStopsBeforeMidnight() {
        val lengthened = event("a", 21 * 60, 23 * 60)
        val others = listOf(event("b", 22 * 60, 23 * 60 + 30))
        assertTrue(chainAfter(lengthened, others).isEmpty())
    }
}
