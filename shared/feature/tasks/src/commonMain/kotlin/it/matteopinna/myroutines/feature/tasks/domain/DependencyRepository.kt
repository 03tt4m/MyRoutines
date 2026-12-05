package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface DependencyRepository {
    fun observe(taskId: String): Flow<TaskDependencies>

    /** The nested dependency tree of [taskId], or null when it uses the flat edges (ADR 0006). */
    fun observeTree(taskId: String): Flow<DependencyNode?>

    /** Replaces the nested tree of [taskId]; null clears it back to the flat edges. */
    suspend fun saveTree(taskId: String, node: DependencyNode?)

    /** Fails with a validation error on "cycle" when [prerequisiteId] already waits for [taskId]. */
    suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind = DependencyKind.STRICT): Outcome<Unit>

    suspend fun setKind(dependencyId: String, kind: DependencyKind): Outcome<Unit>

    /** Sets how the task combines its strict prerequisites. */
    suspend fun setOperator(taskId: String, operator: DependencyOperator): Outcome<Unit>

    suspend fun remove(dependencyId: String): Outcome<Unit>
}

interface OverdueRepository {
    /** Open top-level tasks whose deadline is before [today]. */
    fun observeOverdue(today: LocalDate): Flow<List<Task>>

    /** Moves the deadlines to [day]; the first deadline of each task is kept as the original one. */
    suspend fun reschedule(ids: List<String>, day: LocalDate): Outcome<Unit>
}
