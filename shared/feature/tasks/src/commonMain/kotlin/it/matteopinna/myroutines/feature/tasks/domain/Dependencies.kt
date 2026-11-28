package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.serialization.Serializable

/**
 * How much a prerequisite matters (spec §3 Dependencies). STRICT blocks: the Planner leaves the task out
 * and completing it asks for confirmation. RECOMMENDED asks too, OPTIONAL is only shown.
 */
@Serializable
enum class DependencyKind {
    STRICT,
    RECOMMENDED,
    OPTIONAL,
    ;

    companion object {
        fun fromStorage(value: String): DependencyKind = entries.firstOrNull { it.name == value } ?: STRICT
    }
}

/** How the strict prerequisites of one task combine. AND keeps the historical behavior. */
@Serializable
enum class DependencyOperator {
    AND,
    OR,
    ;

    companion object {
        fun fromStorage(value: String): DependencyOperator = entries.firstOrNull { it.name == value } ?: AND
    }
}

/** One side of a dependency as the editor shows it: the other task and whether it is still open. */
data class DependencyLink(
    val id: String,
    val kind: DependencyKind,
    val taskId: String,
    val title: String,
    val state: TaskState,
    val operator: DependencyOperator = DependencyOperator.AND,
)

data class TaskDependencies(
    /** What this task waits for. */
    val prerequisites: List<DependencyLink> = emptyList(),
    /** The tasks waiting for this one. */
    val dependents: List<DependencyLink> = emptyList(),
    val operator: DependencyOperator = prerequisites.firstOrNull()?.operator ?: DependencyOperator.AND,
)

/** Edges are "task depends on other". */
object DependencyGraph {
    /** True when making [task] depend on [prerequisite] closes a loop, including depending on itself. */
    fun wouldCreateCycle(edges: List<Pair<String, String>>, task: String, prerequisite: String): Boolean {
        if (task == prerequisite) return true
        val next = edges.groupBy({ it.first }, { it.second })
        val seen = mutableSetOf<String>()
        val stack = ArrayDeque(listOf(prerequisite))
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            if (current == task) return true
            if (seen.add(current)) stack.addAll(next[current].orEmpty())
        }
        return false
    }
}

/** Why completing a task needs a confirmation: its open prerequisites, strict first. */
fun Task.needsBypass(): Boolean = state.isOpen && (openStrict > 0 || openRecommended > 0)
