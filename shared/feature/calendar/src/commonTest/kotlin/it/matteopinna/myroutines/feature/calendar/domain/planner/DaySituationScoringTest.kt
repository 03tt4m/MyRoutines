package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DaySituationScoringTest {
    private val day = LocalDate(2026, 11, 28)

    private fun task(context: WorkContext? = null, energy: Energy? = null) =
        Candidate(
            "t",
            "t",
            0,
            asap = false,
            dueDate = null,
            hardDeadline = false,
            plannedDate = null,
            estimateMinutes = 30,
            tier = PlanTier.TARGET,
            inProgress = false,
            context = context,
            energy = energy,
        )

    private fun reasons(candidate: Candidate, situation: DaySituation) =
        PlannerScoring.score(candidate, day, situation).factors.map { it.reason to it.points }

    @Test
    fun nothingChangesUntilTheUserSaysSomething() {
        val task = task(WorkContext.GYM, Energy.HIGH)
        assertEquals(emptyList(), reasons(task, DaySituation.NONE))
        assertEquals(emptyList(), reasons(task(), DaySituation(Energy.LOW, setOf(WorkContext.HOME))))
    }

    @Test
    fun taskForWhereTheUserIsGoesUpAndOneForElsewhereGoesDown() {
        val here = DaySituation(contexts = setOf(WorkContext.HOME, WorkContext.COMPUTER))
        assertEquals(listOf(Reason.CONTEXT_HERE to 10), reasons(task(WorkContext.COMPUTER), here))
        assertEquals(listOf(Reason.CONTEXT_ELSEWHERE to -30), reasons(task(WorkContext.GYM), here))
    }

    @Test
    fun energyMatchesOrPenalisesByStep() {
        val tired = DaySituation(energy = Energy.LOW)
        assertEquals(listOf(Reason.ENERGY_FITS to 10), reasons(task(energy = Energy.LOW), tired))
        assertEquals(listOf(Reason.ENERGY_TOO_HIGH to -15), reasons(task(energy = Energy.MEDIUM), tired))
        assertEquals(listOf(Reason.ENERGY_TOO_HIGH to -30), reasons(task(energy = Energy.HIGH), tired))
        assertEquals(emptyList(), reasons(task(energy = Energy.LOW), DaySituation(energy = Energy.HIGH)))
    }

    @Test
    fun matchingTaskWinsTheOnlySlot() {
        val situation = DaySituation(Energy.LOW, setOf(WorkContext.HOME))
        val fits = task(WorkContext.HOME, Energy.LOW).copy(id = "fits", title = "fits")
        val heavy = task(WorkContext.GYM, Energy.HIGH).copy(id = "heavy", title = "a-heavy")
        val window =
            Availability(
                LocalTime(9, 0),
                LocalTime(9, 40),
                capacityPercent = 100,
                bufferMinutes = 0,
            )
        val plan =
            DayPlanner.plan(
                window,
                0,
                emptyList(),
                listOf(heavy, fits).map { PlannerScoring.score(it, day, situation) },
            )
        assertEquals(listOf("fits"), plan.blocks.map { it.scored.candidate.id })
        assertTrue(plan.left.single().score < 0)
    }
}
