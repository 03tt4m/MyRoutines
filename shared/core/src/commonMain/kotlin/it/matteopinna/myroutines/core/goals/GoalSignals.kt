package it.matteopinna.myroutines.core.goals

import kotlinx.coroutines.flow.Flow

/** An active goal that needs a push, as other features see it. */
data class GoalPush(
    val goalId: String,
    val title: String,
    /** Off track: the target is out of reach at the current pace. Otherwise it is only at risk. */
    val offTrack: Boolean,
)

/**
 * Implemented by the goals feature and read by the Planner (spec §7 "goal contribution"), so neither
 * feature depends on the other (ADR 0002).
 */
interface GoalSignals {
    /** Open tasks linked to a goal at risk or off track, each with its most urgent goal. */
    fun observeTaskPushes(): Flow<Map<String, GoalPush>>

    /**
     * Goals at risk or off track that grow with time spent but have no open task to plan, most urgent first:
     * the Planner proposes a block for each (step 9d).
     */
    fun observeGoalsNeedingTime(): Flow<List<GoalPush>>
}
