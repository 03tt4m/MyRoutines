package it.matteopinna.myroutines.feature.goals.domain

/** What Oggi shows about goals: those that need a push today, plus the daily ones, most urgent first. */
object TodayGoals {
    const val MAX = 3

    fun pick(statuses: List<GoalStatus>): List<GoalStatus> =
        statuses
            .filter { it.goal.state == GoalState.ACTIVE }
            .filter { it.goal.period == GoalPeriod.DAY || it.risk.level in ATTENTION }
            .sortedBy { if (it.risk.level in ATTENTION) 0 else 1 }
            .take(MAX)

    private val ATTENTION = setOf(RiskLevel.OFF_TRACK, RiskLevel.AT_RISK)
}
