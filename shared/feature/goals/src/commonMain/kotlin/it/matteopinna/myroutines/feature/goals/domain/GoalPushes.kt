package it.matteopinna.myroutines.feature.goals.domain

import it.matteopinna.myroutines.core.goals.GoalPush

/** Which open tasks would help a goal that needs a push (spec §7 "goal contribution", §9 Planner). */
object GoalPushes {
    /**
     * Each open task linked to an active goal at risk or off track, with the most urgent of its goals:
     * off track before at risk, then by title so the answer does not depend on the order of the goals.
     * Subgoals of a compound goal count on their own.
     */
    fun byTask(statuses: List<GoalStatus>): Map<String, GoalPush> =
        statuses
            .flatMap { listOf(it) + it.subgoals }
            .filter { it.goal.state == GoalState.ACTIVE && it.risk.level in NEEDS_PUSH }
            .map { status ->
                GoalPush(status.goal.id, status.goal.title, status.risk.level == RiskLevel.OFF_TRACK) to
                    status.data.facts.tasks
                        .filter { it.completedOn == null }
                        .map { it.id }
            }.sortedWith(compareBy({ !it.first.offTrack }, { it.first.title }))
            .fold(mutableMapOf()) { pushes, (push, taskIds) ->
                taskIds.forEach { pushes.getOrPut(it) { push } }
                pushes
            }

    private val NEEDS_PUSH = setOf(RiskLevel.AT_RISK, RiskLevel.OFF_TRACK)
}
