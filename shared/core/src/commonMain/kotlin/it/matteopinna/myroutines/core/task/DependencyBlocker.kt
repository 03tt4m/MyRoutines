package it.matteopinna.myroutines.core.task

import kotlinx.coroutines.flow.Flow

/**
 * Reports the tasks blocked by a nested dependency tree (spec §3 Dependencies, ADR 0006). Implemented by
 * `feature/tasks` and read by `feature/calendar`'s Planner, so neither feature depends on the other
 * (ADR 0002). A task is blocked when its dependency tree is not satisfied and an open STRICT prerequisite
 * remains; the flat `task_dependency` edges keep their existing behavior.
 */
interface DependencyBlocker {
    /** Ids of the tasks currently blocked by their nested dependency tree. */
    fun observeBlocked(): Flow<Set<String>>
}
