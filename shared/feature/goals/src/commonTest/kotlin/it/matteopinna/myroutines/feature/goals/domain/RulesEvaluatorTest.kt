package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RulesEvaluatorTest : GoalEvaluatorFixture() {
    private fun condition(
        metric: RuleMetric,
        value: Int,
        span: RuleSpan,
        lessThan: Boolean = false,
    ) = RuleNode(metric = metric, value = value, span = span, lessThan = lessThan)

    private fun rulesGoal(vararg rules: RuleNode, any: Boolean = false) =
        goal(GoalKind.RULES, GoalPeriod.WEEK, Levels(null, 1.0, null), due = null)
            .copy(rules = RuleNode(any = any, children = rules.toList()))

    private fun entry(on: LocalDate, minutes: Int, id: Int) = ManualEntry("e$id", "g", on, minutes.toDouble(), "")

    private val reading =
        arrayOf(
            condition(RuleMetric.TIME, 20, RuleSpan.DAY),
            condition(RuleMetric.ACTIVE_DAYS, 2, RuleSpan.WEEK),
        )

    @Test
    fun aDayCountsOnlyWhenItReachesTheDailyMinimum() {
        val entries = listOf(entry(monday, 10, 1), entry(today, 25, 2))

        val status = evaluate(rulesGoal(*reading), entries = entries)

        assertEquals(listOf(25, 1), status.checks.map { it.value })
        assertEquals(Reached.NONE, status.reached)
    }

    @Test
    fun entriesOfTheSameDayAddUpAndTheLongerConditionsJudgeTheGoal() {
        val entries = listOf(entry(monday, 10, 1), entry(monday, 15, 2), entry(day(1, monday), 20, 3))

        val status = evaluate(rulesGoal(*reading), entries = entries)

        assertEquals(Reached.TARGET, status.reached)
        assertEquals(1.0, status.value)
    }

    @Test
    fun aLimitIsBrokenWhenItIsReached() {
        val limit = condition(RuleMetric.COUNT, 2, RuleSpan.WEEK, lessThan = true)
        val entries = listOf(entry(monday, 0, 1), entry(today, 0, 2))

        val status = evaluate(rulesGoal(limit), entries = entries)

        assertEquals(RiskLevel.OFF_TRACK, status.risk.level)
    }

    @Test
    fun oneConditionIsEnoughWithOr() {
        val goal =
            rulesGoal(
                condition(RuleMetric.TIME, 600, RuleSpan.LAST_7),
                condition(RuleMetric.COUNT, 1, RuleSpan.LAST_7),
                any = true,
            )

        assertEquals(Reached.TARGET, evaluate(goal, entries = listOf(entry(today, 5, 1))).reached)
    }

    @Test
    fun impossibleConditionsAreRefused() {
        assertEquals(RuleProblem.TOO_MANY_DAYS, condition(RuleMetric.ACTIVE_DAYS, 8, RuleSpan.WEEK).problem())
        assertEquals(RuleProblem.DAYS_IN_A_DAY, condition(RuleMetric.ACTIVE_DAYS, 1, RuleSpan.DAY).problem())
        assertEquals(RuleProblem.TOO_MUCH_TIME, condition(RuleMetric.TIME, 1500, RuleSpan.DAY).problem())
        assertNull(condition(RuleMetric.TIME, 20, RuleSpan.DAY).problem())
    }

    @Test
    fun conditionsSurviveTheTripToText() {
        val rules = RuleNode(children = reading.toList())

        assertEquals(rules, RuleNode.decode(rules.encode()))
    }
}
