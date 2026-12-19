package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Two devices read the tasks in a different order: with the same score and title, the plan must not change (E-A9-4). */
class PlannerTieOrderTest {
    private val day = LocalDate(2026, 11, 26)
    private val halfHour = Availability(LocalTime(9, 0), LocalTime(9, 30), capacityPercent = 100, bufferMinutes = 0)

    private fun call(id: String, due: LocalDate? = null) =
        PlannerScoring.score(
            Candidate(
                id,
                "Chiamare",
                0,
                asap = false,
                due,
                due != null,
                plannedDate = null,
                30,
                PlanTier.TARGET,
                false,
            ),
            day,
        )

    private fun plan(vararg ids: String, due: LocalDate? = null) =
        DayPlanner
            .plan(halfHour, 0, emptyList(), ids.map { call(it, due) }, day = day)
            .blocks
            .map { it.scored.candidate.id }

    @Test
    fun theSameTasksInAnotherOrderGiveTheSamePlan() {
        assertEquals(plan("a", "b"), plan("b", "a"))
    }

    @Test
    fun hardDeadlinesWithTheSameLimitAndScoreToo() {
        assertEquals(plan("a", "b", due = day), plan("b", "a", due = day))
    }
}
