package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TodayGoalsTest {
    private val today = LocalDate(2026, 11, 25)

    private fun status(
        id: String,
        period: GoalPeriod,
        level: RiskLevel,
        state: GoalState = GoalState.ACTIVE,
    ): GoalStatus {
        val goal =
            Goal(id, id, GoalKind.TIME, Levels(null, 600.0, null), LocalDate(2026, 11, 1), period, null, state = state)
        return GoalEvaluator
            .evaluate(GoalData(goal), today)
            .copy(risk = Risk(level))
    }

    @Test
    fun attentionComesBeforeDailyGoalsAndOthersStayOut() {
        val picked =
            TodayGoals.pick(
                listOf(
                    status("calm", GoalPeriod.WEEK, RiskLevel.ON_TRACK),
                    status("daily", GoalPeriod.DAY, RiskLevel.ON_TRACK),
                    status("late", GoalPeriod.MONTH, RiskLevel.OFF_TRACK),
                    status("paused", GoalPeriod.DAY, RiskLevel.AT_RISK, GoalState.PAUSED),
                ),
            )
        assertEquals(listOf("late", "daily"), picked.map { it.goal.id })
    }

    @Test
    fun noMoreThanTheLimit() {
        val many = (1..5).map { status("g$it", GoalPeriod.WEEK, RiskLevel.AT_RISK) }
        assertEquals(TodayGoals.MAX, TodayGoals.pick(many).size)
    }
}
