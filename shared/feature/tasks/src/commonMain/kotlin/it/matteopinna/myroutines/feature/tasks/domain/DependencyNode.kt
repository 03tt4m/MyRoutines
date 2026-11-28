package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A node in a task's dependency tree (spec §3 Dependencies, ADR 0006 nested AND/OR). A leaf is a single
 * prerequisite; a group combines its children with AND (all closed) or OR (at least one closed). Nesting
 * lets a task wait for "A and (B or C)".
 */
@Serializable
sealed interface DependencyNode {
    /** A single prerequisite task and how much it matters. */
    @Serializable
    @SerialName("task")
    data class Task(
        val taskId: String,
        val kind: DependencyKind = DependencyKind.STRICT,
    ) : DependencyNode

    /** A group combining [children] with [operator]. */
    @Serializable
    @SerialName("group")
    data class Group(
        val operator: DependencyOperator,
        val children: List<DependencyNode>,
    ) : DependencyNode

    /**
     * A guarded subtree (spec §3 "conditional"): [node] applies only when [condition] holds; otherwise the
     * dependency is treated as satisfied (it does not apply).
     */
    @Serializable
    @SerialName("when")
    data class When(
        val condition: DependencyCondition,
        val node: DependencyNode,
    ) : DependencyNode

    companion object {
        /**
         * A flat set of prerequisites under one operator, the pre-nesting model. Returns null when there are
         * no prerequisites, a single leaf when there is one, and a group otherwise.
         */
        fun of(prerequisites: List<DependencyLink>, operator: DependencyOperator): DependencyNode? {
            val leaves = prerequisites.map { Task(it.taskId, it.kind) }
            if (leaves.isEmpty()) return null
            return if (leaves.size == 1) leaves.first() else Group(operator, leaves)
        }

        /** A single prerequisite. */
        fun leaf(taskId: String, kind: DependencyKind = DependencyKind.STRICT): DependencyNode = Task(taskId, kind)
    }
}

/** A guard that decides whether a [DependencyNode.When] subtree applies (spec §3 conditional). */
@Serializable
sealed interface DependencyCondition {
    /** The dependency applies only when [taskId] is in [state]. */
    @Serializable
    @SerialName("state")
    data class StateIs(
        val taskId: String,
        val state: TaskState,
    ) : DependencyCondition
}

/**
 * Evaluates a dependency tree against the state of the prerequisite tasks. Pure: the same tree and states
 * always give the same answer, so the Planner, the completion warning and the editor agree.
 */
object DependencyEvaluator {
    /** True when [node] is satisfied: every leaf's prerequisite is closed, combined by the groups. */
    fun isSatisfied(node: DependencyNode, state: (String) -> TaskState): Boolean =
        when (node) {
            is DependencyNode.Task -> {
                state(node.taskId).isOpen.not()
            }

            is DependencyNode.Group -> {
                when (node.operator) {
                    // An empty AND is vacuously satisfied; an empty OR is not.
                    DependencyOperator.AND -> node.children.all { isSatisfied(it, state) }

                    DependencyOperator.OR -> node.children.any { isSatisfied(it, state) }
                }
            }

            // A guarded subtree that does not apply is treated as satisfied.
            is DependencyNode.When -> {
                !conditionHolds(node.condition, state) || isSatisfied(node.node, state)
            }
        }

    private fun conditionHolds(condition: DependencyCondition, state: (String) -> TaskState): Boolean =
        when (condition) {
            is DependencyCondition.StateIs -> state(condition.taskId) == condition.state
        }

    /** True when the task is blocked: not satisfied and at least one open STRICT prerequisite remains. */
    fun isBlocked(node: DependencyNode, state: (String) -> TaskState): Boolean =
        !isSatisfied(node, state) && hasOpen(node, state, setOf(DependencyKind.STRICT))

    /**
     * True when completing the task needs a confirmation: it is blocked, or an open RECOMMENDED prerequisite
     * remains (recommended always warns, even when another branch already satisfies an OR).
     */
    fun needsConfirmation(node: DependencyNode, state: (String) -> TaskState): Boolean =
        isBlocked(node, state) || hasOpen(node, state, setOf(DependencyKind.RECOMMENDED))

    private fun hasOpen(node: DependencyNode, state: (String) -> TaskState, kinds: Set<DependencyKind>): Boolean =
        when (node) {
            is DependencyNode.Task -> node.kind in kinds && state(node.taskId).isOpen
            is DependencyNode.Group -> node.children.any { hasOpen(it, state, kinds) }
            is DependencyNode.When -> conditionHolds(node.condition, state) && hasOpen(node.node, state, kinds)
        }
}
