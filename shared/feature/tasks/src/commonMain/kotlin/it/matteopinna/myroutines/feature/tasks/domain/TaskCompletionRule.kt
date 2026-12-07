package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** What a task can ask before it counts as done (spec §3 Completion criteria). */
enum class TaskCriterion {
    CHECKLIST,
    SUBTASKS,

    /** The time in the ledger reaches the estimate. */
    TIME,
}

/** All the [criteria], or just one with [anyOf]; none means completing is free, as before (ADR 0043). */
data class TaskCompletionRule(
    val criteria: Set<TaskCriterion> = emptySet(),
    val anyOf: Boolean = false,
) {
    val storage: String
        get() =
            if (criteria.isEmpty()) {
                ""
            } else {
                (if (anyOf && criteria.size > 1) "ANY:" else "ALL:") + criteria.sorted().joinToString("+") { it.name }
            }

    fun toggle(criterion: TaskCriterion): TaskCompletionRule =
        copy(criteria = if (criterion in criteria) criteria - criterion else criteria + criterion)

    /** The criteria still holding completion back, given those [met]. */
    fun unmet(met: Set<TaskCriterion>): Set<TaskCriterion> =
        if (anyOf && criteria.any { it in met }) emptySet() else criteria - met

    companion object {
        fun fromStorage(value: String): TaskCompletionRule {
            val names = value.substringAfter(':', "").split('+')
            val criteria = TaskCriterion.entries.filterTo(mutableSetOf()) { it.name in names }
            return TaskCompletionRule(criteria, value.startsWith("ANY:") && criteria.size > 1)
        }
    }
}

/** The completion criteria of tasks; part of [TaskRepository]. */
interface TaskCriteriaRepository {
    fun observeCompletionRule(taskId: String): Flow<TaskCompletionRule> = flowOf(TaskCompletionRule())

    suspend fun setCompletionRule(taskId: String, rule: TaskCompletionRule) {}

    suspend fun unmetCriteria(taskId: String): Set<TaskCriterion> = emptySet()
}
