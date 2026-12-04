package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReplannerTest {
    private val today = LocalDate(2026, 11, 27)
    private val saturday = LocalDate(2026, 11, 28)
    private val sunday = LocalDate(2026, 11, 29)

    // Two free hours a day, no buffer: two one-hour tasks fill a day.
    private val window = Availability(LocalTime(9, 0), LocalTime(11, 0), capacityPercent = 100, bufferMinutes = 0)

    private fun task(id: String, due: LocalDate? = null, planned: LocalDate? = null) =
        Candidate(id, id, 0, asap = false, due, false, planned, 60, PlanTier.TARGET, inProgress = false)

    private fun late(vararg tasks: Candidate) = tasks.map { PlannerScoring.score(it, today) }

    @Test
    fun lateMeansPastDeadlineOrPastPlannedDay() {
        assertTrue(Replanner.isLate(PlannerScoring.score(task("a", due = LocalDate(2026, 11, 20)), today)))
        assertTrue(Replanner.isLate(PlannerScoring.score(task("b", planned = LocalDate(2026, 11, 26)), today)))
        assertFalse(Replanner.isLate(PlannerScoring.score(task("c", due = today), today)))
    }

    @Test
    fun lateTasksFillTheNextDaysWithoutPushingOutTheirOwnTasks() {
        val days =
            listOf(
                // Saturday already has one task of its own: room for one more.
                UpcomingDay(saturday, emptyList(), listOf(task("own", due = saturday))),
                UpcomingDay(sunday, emptyList(), emptyList()),
            )
        val old = LocalDate(2026, 11, 20)
        val moves =
            Replanner.spread(
                late(task("x", due = old), task("y", due = old), task("z", due = old)),
                days,
                window,
            )
        assertEquals(listOf(saturday, sunday, sunday), moves.map { it.day })
    }

    @Test
    fun aTaskWithNoRoomGetsNoDay() {
        val days = listOf(UpcomingDay(saturday, listOf(540..660), emptyList()))
        val moves = Replanner.spread(late(task("x", due = LocalDate(2026, 11, 20))), days, window)
        assertEquals(listOf<LocalDate?>(null), moves.map { it.day })
    }

    @Test
    fun aTaskIsNotMovedBeforeItsStart() {
        val days =
            listOf(UpcomingDay(saturday, emptyList(), emptyList()), UpcomingDay(sunday, emptyList(), emptyList()))
        val waiting = task("x", planned = LocalDate(2026, 11, 20)).copy(startDate = sunday)

        assertEquals(listOf(sunday), Replanner.spread(late(waiting), days, window).map { it.day })
    }
}
