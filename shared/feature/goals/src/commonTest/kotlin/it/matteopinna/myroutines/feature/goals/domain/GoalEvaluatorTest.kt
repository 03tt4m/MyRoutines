package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoalEvaluatorTest {
    /** Wednesday. */
    private val today = LocalDate(2026, 11, 25)
    private val monday = LocalDate(2026, 11, 23)

    private fun goal(
        kind: GoalKind = GoalKind.TIME,
        period: GoalPeriod = GoalPeriod.NONE,
        levels: Levels = Levels(null, 600.0, null),
        start: LocalDate = LocalDate(2026, 11, 1),
        due: LocalDate? = LocalDate(2026, 11, 30),
        state: GoalState = GoalState.ACTIVE,
    ) = Goal("g", "Studiare", kind, levels, start, period, due, state = state)

    private fun day(offset: Int, from: LocalDate = LocalDate(2026, 11, 1)) = from.plus(offset, DateTimeUnit.DAY)

    private fun evaluate(
        goal: Goal,
        activity: List<LoggedTime> = emptyList(),
        tasks: List<LinkedTask> = emptyList(),
        entries: List<ManualEntry> = emptyList(),
        milestones: List<Milestone> = emptyList(),
        links: Int = 1,
    ) = GoalEvaluator.evaluate(GoalData(goal, GoalFacts(activity, tasks), entries, milestones, links), today)

    @Test
    fun weekWindowStartsOnMondayAndRespectsTheGoalStart() {
        val weekly = goal(period = GoalPeriod.WEEK, start = LocalDate(2026, 11, 24), due = null)
        assertEquals(GoalWindow(LocalDate(2026, 11, 24), LocalDate(2026, 11, 29)), weekly.windowAt(today))
        val monthly = goal(period = GoalPeriod.MONTH, due = null)
        assertEquals(GoalWindow(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30)), monthly.windowAt(today))
        assertEquals(
            listOf(GoalWindow(LocalDate(2026, 11, 18), LocalDate(2026, 11, 22))),
            goal(period = GoalPeriod.WEEK, start = LocalDate(2026, 11, 18), due = null).previousWindows(today, 6),
        )
    }

    @Test
    fun timeCountsLinkedMinutesAndManualCorrectionsInsideTheWindow() {
        val status =
            evaluate(
                goal(),
                activity = listOf(LoggedTime(day(-3), 999.0), LoggedTime(day(2), 120.0), LoggedTime(day(4), 60.0)),
                entries = listOf(ManualEntry("e", "g", day(5), -30.0)),
            )
        assertEquals(150.0, status.value)
    }

    @Test
    fun frequencyCountsDaysNotSessions() {
        val status =
            evaluate(
                goal(GoalKind.FREQUENCY, GoalPeriod.WEEK, Levels(2.0, 4.0, 5.0), due = null),
                activity = listOf(LoggedTime(monday, 30.0), LoggedTime(monday, 20.0)),
                tasks = listOf(LinkedTask("t", LocalDate(2026, 11, 24))),
            )
        assertEquals(2.0, status.value)
        assertEquals(Reached.MINIMUM, status.reached)
    }

    @Test
    fun completionIsTheShareOfLinkedTasksDone() {
        val status =
            evaluate(
                goal(GoalKind.COMPLETION, levels = Levels(null, 100.0, null)),
                tasks =
                    listOf(
                        LinkedTask("a", LocalDate(2026, 10, 1)),
                        LinkedTask("b", day(10)),
                        LinkedTask("c", null),
                        LinkedTask("d", null),
                    ),
            )
        assertEquals(50.0, status.value)
    }

    @Test
    fun aSlowPaceIsAtRiskWithReasonsAndProposalsButNothingChanges() {
        // 25 days elapsed, 300 minutes done: 12 a day, 360 by the 30th against a target of 600 (minimum 300).
        val target = goal(levels = Levels(300.0, 600.0, null))
        val status = evaluate(target, activity = listOf(LoggedTime(day(20), 300.0)))
        val forecast = requireNotNull(status.forecast)
        assertEquals(25, forecast.elapsedDays)
        assertEquals(5, forecast.daysLeft)
        assertEquals(360.0, forecast.projected)
        assertEquals(50.0, forecast.neededPerDay)
        assertEquals(RiskLevel.AT_RISK, status.risk.level)
        assertTrue(status.risk.reasons.any { it is RiskReason.Projection })
        assertTrue(status.risk.reasons.any { it is RiskReason.PaceGap })
        assertTrue(Proposal.LowerTarget(360.0) in status.risk.proposals)
        assertTrue(status.risk.proposals.any { it is Proposal.MoveDeadline })
        assertEquals(600.0, status.goal.levels.target)
    }

    @Test
    fun belowTheMinimumIsOffTrack() {
        val status = evaluate(goal(levels = Levels(500.0, 600.0, null)), activity = listOf(LoggedTime(day(1), 50.0)))
        assertEquals(RiskLevel.OFF_TRACK, status.risk.level)
    }

    @Test
    fun reachingTheTargetProposesToCloseTheGoal() {
        val status = evaluate(goal(), activity = listOf(LoggedTime(day(1), 700.0)))
        assertEquals(RiskLevel.DONE, status.risk.level)
        assertEquals(Reached.TARGET, status.reached)
        assertEquals(listOf<Proposal>(Proposal.MarkCompleted), status.risk.proposals)
        assertNull(requireNotNull(status.forecast).neededPerDay)
    }

    @Test
    fun pastDeadlineIsOverdue() {
        val status = evaluate(goal(due = LocalDate(2026, 11, 20)), activity = listOf(LoggedTime(day(1), 100.0)))
        assertEquals(RiskLevel.OFF_TRACK, status.risk.level)
        assertIs<RiskReason.Overdue>(status.risk.reasons.first())
    }

    @Test
    fun withoutLinksOrEntriesThereIsNothingToJudge() {
        val status = evaluate(goal(), links = 0)
        assertEquals(RiskLevel.NO_DATA, status.risk.level)
        assertEquals(listOf<Proposal>(Proposal.AddLinks), status.risk.proposals)
    }

    @Test
    fun theFirstDaysAreTooEarly() {
        val weekly = goal(period = GoalPeriod.WEEK, levels = Levels(null, 300.0, null), start = today, due = null)
        assertEquals(RiskLevel.TOO_EARLY, evaluate(weekly).risk.level)
    }

    @Test
    fun pausedGoalsAreNotJudged() {
        val status = evaluate(goal(state = GoalState.PAUSED))
        assertEquals(RiskLevel.INACTIVE, status.risk.level)
        assertNull(status.forecast)
    }

    @Test
    fun previousPeriodsGiveTheHitRate() {
        val weekly = goal(period = GoalPeriod.WEEK, levels = Levels(null, 60.0, null), due = null)
        val status =
            evaluate(
                weekly,
                activity =
                    listOf(
                        LoggedTime(LocalDate(2026, 11, 17), 90.0),
                        LoggedTime(LocalDate(2026, 11, 10), 10.0),
                    ),
            )
        // Three full weeks and the 1st of November, the goal's first day.
        assertEquals(4, status.history.size)
        assertEquals(listOf(90.0, 10.0, 0.0, 0.0), status.history.map { it.value })
        assertTrue(RiskReason.HitRate(1, 4) in status.risk.reasons)
    }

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
