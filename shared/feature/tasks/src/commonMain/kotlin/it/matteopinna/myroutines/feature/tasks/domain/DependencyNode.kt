package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.core.rule.RuleOperator
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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

    /** Entities (tasks) this node reads the state or fields of, for building the rule context. */
    val referencedEntityIds: Set<String>
        get() =
            when (this) {
                is Task -> {
                    setOf(taskId)
                }

                is Group -> {
                    children.flatMapTo(mutableSetOf()) { it.referencedEntityIds }
                }

                is When -> {
                    buildSet {
                        addAll(node.referencedEntityIds)
                        condition.entityId?.let(::add)
                    }
                }
            }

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

    /** The dependency applies only when the custom field [fieldId] of [taskId] is one of [values]. */
    @Serializable
    @SerialName("field")
    data class FieldIs(
        val taskId: String,
        val fieldId: String,
        val values: Set<String>,
    ) : DependencyCondition

    /** The dependency applies only when the user is in one of [places]. */
    @Serializable
    @SerialName("place")
    data class PlaceIs(
        val places: Set<String>,
    ) : DependencyCondition

    /** The dependency applies only when an event exists on [day]. */
    @Serializable
    @SerialName("event")
    data class CalendarEventOn(
        val day: LocalDate,
    ) : DependencyCondition

    /** The task this condition reads, or null when it reads the day context instead. */
    val entityId: String?
        get() =
            when (this) {
                is StateIs -> taskId
                is FieldIs -> taskId
                is PlaceIs, is CalendarEventOn -> null
            }
}

/**
 * Evaluates a dependency tree against the state of the prerequisite tasks. Pure: the same tree and states
 * always give the same answer, so the Planner, the completion warning and the editor agree. [fields] reads a
 * custom field value of a task (null when unknown); conditions that need it simply never hold without it.
 */
object DependencyEvaluator {
    /** True when [node] is satisfied: every leaf's prerequisite is closed, combined by the groups. */
    fun isSatisfied(
        node: DependencyNode,
        state: (String) -> TaskState,
        fields: (String, String) -> String? = { _, _ -> null },
        signals: RuleContextProvider = EmptyRuleContextProvider,
    ): Boolean {
        val ids = node.referencedEntityIds
        val context =
            RuleContext(
                now = LocalTime(0, 0),
                openEntities = ids.filter { state(it).isOpen }.toSet(),
                states = ids.associate { it to state(it).name },
                fields = fields,
                places = signals.places(),
                calendarDays = signals.calendarDays(),
            )
        return RuleEvaluator.isSatisfied(node.toRuleNode(), context)
    }

    private fun conditionHolds(
        condition: DependencyCondition,
        state: (String) -> TaskState,
        fields: (String, String) -> String?,
        signals: RuleContextProvider,
    ): Boolean =
        when (condition) {
            is DependencyCondition.StateIs -> state(condition.taskId) == condition.state
            is DependencyCondition.FieldIs -> fields(condition.taskId, condition.fieldId) in condition.values
            is DependencyCondition.PlaceIs -> condition.places.any { it in signals.places() }
            is DependencyCondition.CalendarEventOn -> condition.day in signals.calendarDays()
        }

    /** True when the task is blocked: not satisfied and at least one open STRICT prerequisite remains. */
    fun isBlocked(
        node: DependencyNode,
        state: (String) -> TaskState,
        fields: (String, String) -> String? = { _, _ -> null },
        signals: RuleContextProvider = EmptyRuleContextProvider,
    ): Boolean =
        !isSatisfied(node, state, fields, signals) &&
            hasOpen(node, state, setOf(DependencyKind.STRICT), fields, signals)

    /**
     * True when completing the task needs a confirmation: it is blocked, or an open RECOMMENDED prerequisite
     * remains (recommended always warns, even when another branch already satisfies an OR).
     */
    fun needsConfirmation(
        node: DependencyNode,
        state: (String) -> TaskState,
        fields: (String, String) -> String? = { _, _ -> null },
        signals: RuleContextProvider = EmptyRuleContextProvider,
    ): Boolean =
        isBlocked(node, state, fields, signals) ||
            hasOpen(node, state, setOf(DependencyKind.RECOMMENDED), fields, signals)

    private fun hasOpen(
        node: DependencyNode,
        state: (String) -> TaskState,
        kinds: Set<DependencyKind>,
        fields: (String, String) -> String?,
        signals: RuleContextProvider,
    ): Boolean =
        when (node) {
            is DependencyNode.Task -> {
                node.kind in kinds && state(node.taskId).isOpen
            }

            is DependencyNode.Group -> {
                node.children.any { hasOpen(it, state, kinds, fields, signals) }
            }

            is DependencyNode.When -> {
                conditionHolds(node.condition, state, fields, signals) &&
                    hasOpen(node.node, state, kinds, fields, signals)
            }
        }
}

internal fun DependencyNode.toRuleNode(): RuleNode =
    when (this) {
        is DependencyNode.Task -> {
            RuleNode.Leaf(RuleCondition.IsClosed(taskId), tag = kind.name)
        }

        is DependencyNode.Group -> {
            RuleNode.Group(operator.toRuleOperator(), children.map { it.toRuleNode() })
        }

        is DependencyNode.When -> {
            RuleNode.Group(
                RuleOperator.OR,
                listOf(RuleNode.Not(RuleNode.Leaf(condition.toRuleCondition())), node.toRuleNode()),
            )
        }
    }

/** Rebuilds a [DependencyNode] from a [RuleNode] produced by [toRuleNode] (kind carried in the leaf tag). */
internal fun RuleNode.toDependencyNode(): DependencyNode =
    when (this) {
        is RuleNode.Leaf -> {
            DependencyNode.Task(
                (condition as? RuleCondition.IsClosed)?.entityId ?: error("a dependency leaf must be IsClosed"),
                DependencyKind.fromStorage(tag ?: DependencyKind.STRICT.name),
            )
        }

        is RuleNode.Group -> {
            val guard = (children.firstOrNull() as? RuleNode.Not)?.child as? RuleNode.Leaf
            if (operator == RuleOperator.OR && children.size == 2 && guard != null) {
                DependencyNode.When(guard.condition.toDependencyCondition(), children[1].toDependencyNode())
            } else {
                DependencyNode.Group(operator.toDependencyOperator(), children.map { it.toDependencyNode() })
            }
        }

        is RuleNode.Not -> {
            error("unexpected Not at the root of a dependency tree")
        }
    }

private fun RuleCondition.toDependencyCondition(): DependencyCondition =
    when (this) {
        is RuleCondition.StateIs -> DependencyCondition.StateIs(entityId, TaskState.fromStorage(state))

        is RuleCondition.FieldIs -> DependencyCondition.FieldIs(entityId, fieldId, values)

        is RuleCondition.PlaceIs -> DependencyCondition.PlaceIs(places)

        is RuleCondition.CalendarEventOn -> DependencyCondition.CalendarEventOn(day)

        is RuleCondition.ProfileIs,
        is RuleCondition.EnergyIs,
        is RuleCondition.AfterTime,
        is RuleCondition.Completed,
        is RuleCondition.IsClosed,
        -> error("condition not representable as a dependency guard")
    }

private fun RuleOperator.toDependencyOperator(): DependencyOperator =
    when (this) {
        RuleOperator.AND -> DependencyOperator.AND
        RuleOperator.OR -> DependencyOperator.OR
    }

/**
 * Persists a dependency tree as the unified [RuleNode] (ADR 0012), with the dependency kind carried in the
 * leaf tag. Replaces the former `DependencyNode` JSON codec for storage.
 */
internal object DependencyTreeRuleCodec {
    fun encode(node: DependencyNode?): String = RuleNodeCodec.encode(node?.toRuleNode())

    fun decode(raw: String?): DependencyNode? = RuleNodeCodec.decode(raw)?.toDependencyNode()
}

private fun DependencyOperator.toRuleOperator(): RuleOperator =
    when (this) {
        DependencyOperator.AND -> RuleOperator.AND
        DependencyOperator.OR -> RuleOperator.OR
    }

private fun DependencyCondition.toRuleCondition(): RuleCondition =
    when (this) {
        is DependencyCondition.StateIs -> RuleCondition.StateIs(taskId, state.name)
        is DependencyCondition.FieldIs -> RuleCondition.FieldIs(taskId, fieldId, values)
        is DependencyCondition.PlaceIs -> RuleCondition.PlaceIs(places)
        is DependencyCondition.CalendarEventOn -> RuleCondition.CalendarEventOn(day)
    }
