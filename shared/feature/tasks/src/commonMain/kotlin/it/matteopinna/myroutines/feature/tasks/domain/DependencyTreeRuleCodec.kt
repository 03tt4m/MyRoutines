package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.core.rule.RuleOperator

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
            // A `When` is encoded as OR(Not(guard), node): detect that exact shape to rebuild it.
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

    /** A tree that is not a dependency tree reads as none, never as an error in the lists that show it. */
    fun decode(
        raw: String?,
    ): DependencyNode? = RuleNodeCodec.decode(raw)?.let { runCatching { it.toDependencyNode() }.getOrNull() }
}

private fun DependencyOperator.toRuleOperator(): RuleOperator =
    when (this) {
        DependencyOperator.AND -> RuleOperator.AND
        DependencyOperator.OR -> RuleOperator.OR
    }

internal fun DependencyCondition.toRuleCondition(): RuleCondition =
    when (this) {
        is DependencyCondition.StateIs -> RuleCondition.StateIs(taskId, state.name)
        is DependencyCondition.FieldIs -> RuleCondition.FieldIs(taskId, fieldId, values)
        is DependencyCondition.PlaceIs -> RuleCondition.PlaceIs(places)
        is DependencyCondition.CalendarEventOn -> RuleCondition.CalendarEventOn(day)
    }
