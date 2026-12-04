package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate

/** Compound: how many subgoals reached their target (or were completed) against how many are required. */
internal fun evaluateCompound(data: GoalData, today: LocalDate): GoalStatus {
    val goal = data.goal
    val children = data.subgoals.map { GoalEvaluator.evaluate(it, today) }
    val counted = children.filter { it.goal.state != GoalState.ABANDONED }
    val value = counted.count { it.reached >= Reached.TARGET || it.goal.state == GoalState.COMPLETED }.toDouble()
    val behind = counted.count { it.risk.level == RiskLevel.AT_RISK || it.risk.level == RiskLevel.OFF_TRACK }
    val risk =
        when {
            goal.state != GoalState.ACTIVE -> {
                Risk(RiskLevel.INACTIVE)
            }

            value >= goal.levels.target -> {
                Risk(RiskLevel.DONE, listOf(RiskReason.Reached), listOf(Proposal.MarkCompleted))
            }

            children.isEmpty() -> {
                Risk(RiskLevel.NO_DATA, listOf(RiskReason.NoSubgoals))
            }

            behind > 0 -> {
                Risk(RiskLevel.AT_RISK, listOf(RiskReason.SubgoalsBehind(behind)))
            }

            else -> {
                Risk(RiskLevel.ON_TRACK)
            }
        }
    return GoalStatus(
        data = data,
        window = goal.windowAt(today),
        value = value,
        reached = GoalEvaluator.reachedLevel(goal.levels, value),
        trend = emptyList(),
        forecast = null,
        risk = risk,
        history = emptyList(),
        milestones = GoalEvaluator.milestones(data, emptyMap(), value, today),
        lastActive = null,
        subgoals = children,
    )
}
