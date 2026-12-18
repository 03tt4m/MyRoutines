package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoalEvaluatorMilestoneTest : GoalEvaluatorFixture() {
    @Test
    fun automaticMilestonesReachThemselvesOnTheRightDay() {
        val status =
            evaluate(
                goal(),
                activity = listOf(LoggedTime(day(2), 100.0), LoggedTime(day(5), 150.0)),
                milestones =
                    listOf(
                        Milestone("m1", "g", "Metà strada", threshold = 200.0),
                        Milestone("m2", "g", "Quasi", threshold = 500.0, dueDate = LocalDate(2026, 11, 20)),
                        Milestone("m3", "g", "A mano"),
                    ),
            )
        val (half, almost, manual) = status.milestones
        assertTrue(half.reached)
        assertEquals(day(5), half.reachedOn)
        assertTrue(!almost.reached && almost.overdue)
        assertTrue(!manual.reached)
    }

    @Test
    fun aMilestoneWaitsForTheOneItOpensAfter() {
        val status =
            evaluate(
                goal(),
                activity = listOf(LoggedTime(day(2), 300.0)),
                milestones =
                    listOf(
                        Milestone("m1", "g", "Prima"),
                        Milestone("m2", "g", "Dopo", threshold = 200.0, afterId = "m1"),
                        Milestone("m3", "g", "Orfana", threshold = 200.0, afterId = "sparita"),
                    ),
            )
        val (_, waiting, orphan) = status.milestones
        assertTrue(!waiting.reached)
        assertEquals("Prima", waiting.waitingFor)
        assertTrue(orphan.reached)
    }

    @Test
    fun forecastWithoutDeadlineEstimatesTheDate() {
        val open = goal(due = null, levels = Levels(null, 1000.0, null))
        val status = evaluate(open, activity = listOf(LoggedTime(day(20), 500.0)))
        val forecast = requireNotNull(status.forecast)
        assertNull(forecast.projected)
        assertEquals(20.0, forecast.pacePerDay)
        assertEquals(today.plus(25, DateTimeUnit.DAY), forecast.expectedDate)
        assertEquals(RiskLevel.OPEN_ENDED, status.risk.level)
    }

    @Test
    fun levelsMustBeOrdered() {
        assertIs<Levels>(Levels(1.0, 2.0, 3.0).also { assertNull(it.validate()) })
        assertEquals("minimum", Levels(3.0, 2.0, null).validate()?.field)
        assertEquals("ideal", Levels(null, 2.0, 1.0).validate()?.field)
        assertEquals("target", Levels(null, 0.0, null).validate()?.field)
    }

    @Test
    fun stateChangesMapToHistoryEvents() {
        assertEquals(GoalEventKind.PAUSED, GoalEventKind.forState(GoalState.ACTIVE, GoalState.PAUSED))
        assertEquals(GoalEventKind.RESUMED, GoalEventKind.forState(GoalState.PAUSED, GoalState.ACTIVE))
        assertEquals(GoalEventKind.REACTIVATED, GoalEventKind.forState(GoalState.ABANDONED, GoalState.ACTIVE))
        assertNull(GoalEventKind.forState(GoalState.ACTIVE, GoalState.ACTIVE))
    }
}
