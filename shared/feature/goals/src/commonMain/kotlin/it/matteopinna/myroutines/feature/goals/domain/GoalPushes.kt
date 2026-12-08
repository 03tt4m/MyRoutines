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

    /**
     * Active goals at risk or off track that grow with activity (time, frequency, days in a row) and have no open
     * linked task: time in a block is what they need. Off track first, then by title.
     */
    fun needingTime(statuses: List<GoalStatus>): List<GoalPush> =
        statuses
            .flatMap { listOf(it) + it.subgoals }
            .filter { it.goal.state == GoalState.ACTIVE && it.risk.level in NEEDS_PUSH }
            .filter { it.goal.kind in TIME_KINDS }
            .filter { status ->
                status.data.facts.tasks
                    .none { it.completedOn == null }
            }.map { GoalPush(it.goal.id, it.goal.title, it.risk.level == RiskLevel.OFF_TRACK) }
            .sortedWith(compareBy({ !it.offTrack }, { it.title }))

    private val NEEDS_PUSH = setOf(RiskLevel.AT_RISK, RiskLevel.OFF_TRACK)
    private val TIME_KINDS = setOf(GoalKind.TIME, GoalKind.FREQUENCY, GoalKind.CONSISTENCY, GoalKind.RULES)
}
