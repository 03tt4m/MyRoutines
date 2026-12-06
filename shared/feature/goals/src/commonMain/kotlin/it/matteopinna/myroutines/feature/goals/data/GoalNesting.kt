package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.goals.domain.Goal
import kotlinx.coroutines.withContext

/** Where a goal may sit among compound goals (ADR 0025). */
internal class GoalNesting(
    database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
    private val goals = database.goalQueries

    /** Nesting is safe: the chain above the parent never meets the goal, and neither goes deeper than the limit. */
    suspend fun fitsUnder(goal: Goal, parentId: String): Boolean =
        withContext(dispatchers.io) {
            var depth = 1
            var current: String? = parentId
            while (current != null) {
                if (current == goal.id || depth > Goal.MAX_DEPTH) return@withContext false
                current = goals.selectById(current).executeAsOneOrNull()?.parent_id
                depth++
            }
            depth - 1 + subtreeDepth(goal.id) <= Goal.MAX_DEPTH
        }

    private fun subtreeDepth(goalId: String): Int =
        goals
            .selectAll()
            .executeAsList()
            .filter { it.parent_id == goalId }
            .maxOfOrNull { 1 + subtreeDepth(it.id) } ?: 0
}
