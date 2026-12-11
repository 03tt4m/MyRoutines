package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class UserOrderTest {
    private fun scored(id: String, points: Int) =
        Scored(
            Candidate(
                id,
                id,
                0,
                asap = false,
                null,
                false,
                plannedDate = null,
                60,
                PlanTier.TARGET,
                inProgress = false,
            ),
            listOf(Factor(Reason.PRIORITY, points)),
        )

    private val all = listOf(scored("a", 30), scored("b", 20), scored("c", 10))

    private val day = Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 0)

    @Test
    fun movingKeepsOnlyWhatTheUserPlaced() {
        val ids = listOf("a", "b", "c", "d")

        assertEquals(listOf("c", "a", "b"), movedOrder(ids, from = 2, to = 0, lastPinned = -1))
        assertEquals(listOf("b", "a"), movedOrder(ids, from = 0, to = 1, lastPinned = -1))
        // Rows pinned earlier stay pinned, also below the ones moved now.
        assertEquals(listOf("b", "a", "c"), movedOrder(ids, from = 1, to = 0, lastPinned = 2))
        // A move out of the list changes nothing.
        assertEquals(emptyList(), movedOrder(ids, from = 0, to = -1, lastPinned = -1))
    }

    @Test
    fun theUserOrderComesFirstAndTheRestStaysByScore() {
        val arranged = all.arranged(listOf("c", "gone"))

        assertEquals(listOf("c", "a", "b"), arranged.inShownOrder().map { it.candidate.id })
    }

    @Test
    fun theProposalFollowsTheUserOrder() {
        val plan = DayPlanner.plan(day, fromMinute = 0, busy = emptyList(), candidates = all.arranged(listOf("c", "b")))

        assertEquals(listOf("c", "b", "a"), plan.blocks.map { it.scored.candidate.id })
    }
}
