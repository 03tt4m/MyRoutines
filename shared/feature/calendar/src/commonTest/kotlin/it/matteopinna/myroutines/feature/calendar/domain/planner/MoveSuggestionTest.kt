package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class MoveSuggestionTest {
    private val today = LocalDate(2026, 12, 10)
    private val window = Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 0)

    private fun placed(start: Int, deadline: Int? = null, spots: List<PlaceSpot> = emptyList()) =
        PlacedTask(
            ScheduledTask("p", "p", today, start, 60, deadline?.let { HardDeadline(today, it) }, spots),
            start..start + 60,
        )

    private fun suggest(
        task: PlacedTask,
        busy: List<IntRange> = listOf(task.minutes),
        anchors: List<PlaceAnchor> = emptyList(),
        candidates: List<Scored> = emptyList(),
    ): List<MoveSuggestion> {
        val plan = DayPlanner.plan(window, 0, busy, candidates, anchors, today)
        return suggestMoves(DayRoom(today, window, 0, busy, anchors, plan), listOf(task))
    }

    @Test
    fun aTaskPlacedAfterItsDeadlineIsBroughtBeforeIt() {
        val move = suggest(placed(15 * 60, deadline = 12 * 60)).single()

        assertEquals(9 * 60 to MoveReason.BeforeDeadline, move.toMinute to move.reason)
    }

    @Test
    fun aTaskOfACommitmentPlaceGoesNextToItOnce() {
        val spots = listOf(PlaceSpot("Palestra"))
        val event = 14 * 60..15 * 60
        val anchors = listOf(PlaceAnchor(event.first, "Palestra", event.last))
        val away = placed(9 * 60, spots = spots)
        val there = placed(13 * 60, spots = spots)

        assertEquals(13 * 60, suggest(away, listOf(away.minutes, event), anchors).single().toMinute)
        assertEquals(emptyList(), suggest(there, listOf(there.minutes, event), anchors))
    }

    @Test
    fun aTaskMovesToLeaveRoomForOneThatStaysOut() {
        val long =
            Candidate("l", "lunga", 0, asap = false, null, false, null, 180, PlanTier.TARGET, inProgress = false)
        val task = placed(11 * 60)
        // Free: 9-11 and 12-14, then 16-17: the long task needs the three hours around the placed one.
        val busy = listOf(task.minutes, 14 * 60..16 * 60, 17 * 60..18 * 60)

        val move = suggest(task, busy, candidates = listOf(PlannerScoring.score(long, today))).single()

        assertEquals(MoveReason.MakesRoom("lunga"), move.reason)
        assertEquals(12 * 60, move.toMinute)
    }

    @Test
    fun aQuickTaskPutOverAnEventStaysThereUnlessItsDeadlineAsks() {
        val spots = listOf(PlaceSpot("Palestra"))
        val anchors = listOf(PlaceAnchor(14 * 60, "Palestra", 15 * 60))
        val over = placed(9 * 60, spots = spots).copy(onEvent = true)
        val late = placed(15 * 60, deadline = 12 * 60).copy(onEvent = true)

        assertEquals(emptyList(), suggest(over, listOf(over.minutes, 14 * 60..15 * 60), anchors))
        assertEquals(MoveReason.BeforeDeadline, suggest(late).single().reason)
    }
}
