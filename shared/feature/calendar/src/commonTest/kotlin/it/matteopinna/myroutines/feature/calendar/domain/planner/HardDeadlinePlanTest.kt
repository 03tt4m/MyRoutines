package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HardDeadlinePlanTest {
    private val day = LocalDate(2026, 12, 10)

    // 9:00-18:00, everything may be planned, no buffer.
    private val window = Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 0)

    private fun task(
        id: String,
        minutes: Int,
        dueMinute: Int? = null,
        hard: Boolean = false,
        due: LocalDate? = day,
        tier: PlanTier = PlanTier.TARGET,
    ) = Candidate(id, id, 0, asap = false, due, hard, plannedDate = null, minutes, tier, inProgress = false)
        .copy(dueMinute = dueMinute)

    private fun plan(vararg tasks: Candidate, availability: Availability = window, busy: List<IntRange> = emptyList()) =
        DayPlanner.plan(availability, 0, busy, tasks.map { PlannerScoring.score(it, day) }, day = day)

    @Test
    fun aHardDeadlineTaskGoesBeforeEvenAnEssentialOne() {
        val plan =
            plan(
                task("essential", 120, tier = PlanTier.ESSENTIAL, due = null),
                task("report", 60, dueMinute = 600, hard = true),
            )

        val report = plan.blocks.first { it.scored.candidate.id == "report" }
        assertEquals(540, report.startMinute)
        assertFalse(report.late)
    }

    @Test
    fun theCapacityDoesNotKeepAHardDeadlineTaskOut() {
        val plan = plan(task("report", 120, hard = true), availability = window.copy(capacityPercent = 10))

        assertEquals(1, plan.blocks.size)
    }

    @Test
    fun withNoRoomBeforeTheDeadlineTheBlockIsMarkedLate() {
        val plan = plan(task("report", 60, dueMinute = 600, hard = true), busy = listOf(540..600))

        val block = plan.blocks.single()
        assertEquals(600, block.startMinute)
        assertTrue(block.late)
    }

    @Test
    fun aFlexibleDeadlineKeepsTheUsualOrder() {
        val plan =
            plan(
                task("essential", 60, tier = PlanTier.ESSENTIAL, due = null),
                task("report", 60, dueMinute = 600),
            )

        assertEquals(
            "essential",
            plan.blocks
                .first()
                .scored.candidate.id,
        )
        assertFalse(plan.blocks.any { it.late })
    }
}
