package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

abstract class GoalEvaluatorFixture {
    /** Wednesday. */
    internal val today = LocalDate(2026, 11, 25)

    internal val monday = LocalDate(2026, 11, 23)

    internal fun goal(
        kind: GoalKind = GoalKind.TIME,
        period: GoalPeriod = GoalPeriod.NONE,
        levels: Levels = Levels(null, 600.0, null),
        start: LocalDate = LocalDate(2026, 11, 1),
        due: LocalDate? = LocalDate(2026, 11, 30),
        state: GoalState = GoalState.ACTIVE,
    ) = Goal("g", "Studiare", kind, levels, start, period, due, state = state)

    internal fun day(offset: Int, from: LocalDate = LocalDate(2026, 11, 1)) = from.plus(offset, DateTimeUnit.DAY)

    internal fun evaluate(
        goal: Goal,
        activity: List<LoggedTime> = emptyList(),
        tasks: List<LinkedTask> = emptyList(),
        entries: List<ManualEntry> = emptyList(),
        milestones: List<Milestone> = emptyList(),
        links: Int = 1,
    ) = GoalEvaluator.evaluate(GoalData(goal, GoalFacts(activity, tasks), entries, milestones, links), today)
}
