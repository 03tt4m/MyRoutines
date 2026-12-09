package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.goals.GoalPush
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PlannerBlock3Test {
    private fun scored(id: String, points: Int, place: String? = null) =
        Scored(
            Candidate.forGoal(GoalPush(id, id, offTrack = false)).copy(id = id, goal = null, placeId = place),
            if (points == 0) emptyList() else listOf(Factor(Reason.PRIORITY, points)),
        )

    @Test
    fun blockedHoursSurviveStorageAndSplitAtMidnight() {
        val night = BlockedHours.of(23 * 60, 7 * 60)

        assertEquals(listOf(0..7 * 60, 23 * 60..24 * 60), night)
        assertEquals(night, BlockedHours.decode(BlockedHours.encode(night)))
        assertEquals(emptyList(), BlockedHours.of(60, 60))
        assertEquals(emptyList(), BlockedHours.decode("rotto,90-30,10-2000"))
    }

    @Test
    fun levelsFollowTheScore() {
        val levels = listOf(0, -5, 10, 20, 40, 70, 110).map { PriorityLevel.of(scored("t", it)) }

        assertEquals(PriorityLevel.entries, levels)
    }

    @Test
    fun tasksOfTheSamePlaceAreProposedOneAfterTheOther() {
        val availability =
            Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 0)
        val tasks = listOf(scored("a", 50, "casa"), scored("b", 40), scored("c", 30, "casa"))

        val plan = DayPlanner.plan(availability, 0, emptyList(), tasks)

        assertEquals(listOf("a", "c", "b"), plan.blocks.map { it.scored.candidate.id })
    }

    @Test
    fun taskOfTheSamePlaceGoesRightBeforeTheCommitmentThere() {
        val availability =
            Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 0)
        val task = scored("a", 50)
        val atCri = task.copy(candidate = task.candidate.copy(placeTitle = "CRI Jesi", estimateMinutes = 30))
        val event = 14 * 60..15 * 60

        val plan =
            DayPlanner.plan(availability, 0, listOf(event), listOf(atCri), listOf(PlaceAnchor(14 * 60, "cri jesi")))
        val elsewhere = DayPlanner.plan(availability, 0, listOf(event), listOf(atCri))

        assertEquals(13 * 60 + 30, plan.blocks.single().startMinute)
        assertEquals(9 * 60, elsewhere.blocks.single().startMinute)
    }
}
