package it.matteopinna.myroutines.feature.calendar.domain.review

import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekPlannerTest {
    private val monday = LocalDate(2026, 11, 23)
    private val week = (0 until 7).map { monday.plus(it, DateTimeUnit.DAY) }

    private fun task(
        id: String,
        minutes: Int = 60,
        due: LocalDate? = null,
        tier: PlanTier = PlanTier.TARGET,
    ): Scored =
        PlannerScoring.score(
            Candidate(
                id = id,
                title = id,
                priority = 0,
                asap = false,
                dueDate = due,
                hardDeadline = false,
                plannedDate = null,
                estimateMinutes = minutes,
                tier = tier,
                inProgress = false,
            ),
            monday,
        )

    private fun loads(capacity: Int = 120, planned: Map<LocalDate, Int> = emptyMap()) =
        week.map { DayLoad(it, capacity, planned[it] ?: 0) }

    @Test
    fun weekStartsOnMonday() {
        assertEquals(monday, LocalDate(2026, 11, 29).weekStart())
        assertEquals(monday, monday.weekStart())
        assertEquals(monday, LocalDate(2026, 11, 26).weekStart())
    }

    @Test
    fun tasksGoToTheDaysWithMoreRoom() {
        val busy = week.take(6).associateWith { 120 }
        val proposal = WeekPlanner.distribute(loads(planned = busy), listOf(task("a")), monday, 30)
        assertEquals(mapOf("a" to week[6]), proposal.assignments)
    }

    @Test
    fun loadIsSpreadInsteadOfPiledOnTheFirstDay() {
        val tasks = (1..3).map { task("t$it") }
        val proposal = WeekPlanner.distribute(loads(), tasks, monday, 30)
        assertEquals(
            3,
            proposal.assignments.values
                .toSet()
                .size,
        )
    }

    @Test
    fun deadlinesAreRespected() {
        val proposal = WeekPlanner.distribute(loads(), listOf(task("due", due = week[1])), monday, 30)
        assertTrue(proposal.assignments.getValue("due") <= week[1])
    }

    @Test
    fun pastDaysAreSkippedAndOverdueTasksGoToTheFirstOpenDay() {
        val wednesday = week[2]
        val proposal = WeekPlanner.distribute(loads(), listOf(task("late", due = monday)), wednesday, 30)
        assertEquals(mapOf("late" to wednesday), proposal.assignments)
    }

    @Test
    fun onlyEssentialTasksMayOverloadADay() {
        val full = loads(capacity = 30)
        val proposal =
            WeekPlanner.distribute(
                full,
                listOf(task("big"), task("vital", tier = PlanTier.ESSENTIAL)),
                monday,
                30,
            )
        assertEquals(setOf("vital"), proposal.assignments.keys)
        assertEquals(listOf("big"), proposal.left.map { it.candidate.id })
        assertTrue(proposal.loads.any { it.overloaded })
    }

    @Test
    fun missingEstimatesUseTheDefaultLength() {
        val noEstimate = task("x").let { it.copy(candidate = it.candidate.copy(estimateMinutes = null)) }
        val proposal = WeekPlanner.distribute(loads(), listOf(noEstimate), monday, 45)
        val day = proposal.assignments.getValue("x")
        assertEquals(45, proposal.loads.single { it.day == day }.plannedMinutes)
    }

    @Test
    fun noTaskGoesBeforeItsStart() {
        val late = task("late")
        val never = task("never")
        val thursday = week[3]

        val proposal =
            WeekPlanner.distribute(
                loads(),
                listOf(
                    late.copy(candidate = late.candidate.copy(startDate = thursday)),
                    never.copy(candidate = never.candidate.copy(startDate = monday.plus(30, DateTimeUnit.DAY))),
                ),
                monday,
                30,
            )

        assertTrue(proposal.assignments.getValue("late") >= thursday)
        assertEquals(listOf("never"), proposal.left.map { it.candidate.id })
    }
}
