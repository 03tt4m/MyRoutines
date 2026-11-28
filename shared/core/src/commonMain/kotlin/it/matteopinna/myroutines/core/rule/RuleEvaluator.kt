package it.matteopinna.myroutines.core.rule

/**
 * Evaluates a [RuleNode] against a [RuleContext] (ADR 0012). Pure: the same node and context always give
 * the same answer, so every consumer (routines, dependencies, recurrences) agrees on the outcome.
 */
object RuleEvaluator {
    fun isSatisfied(node: RuleNode, context: RuleContext): Boolean =
        when (node) {
            is RuleNode.Leaf -> {
                holds(node.condition, context)
            }

            is RuleNode.Group -> {
                when (node.operator) {
                    // An empty AND is vacuously satisfied; an empty OR is not.
                    RuleOperator.AND -> node.children.all { isSatisfied(it, context) }

                    RuleOperator.OR -> node.children.any { isSatisfied(it, context) }
                }
            }

            is RuleNode.Not -> {
                !isSatisfied(node.child, context)
            }
        }

    private fun holds(condition: RuleCondition, context: RuleContext): Boolean =
        when (condition) {
            is RuleCondition.StateIs -> context.states[condition.entityId] == condition.state

            // A missing field (null) is not in values, so the condition does not hold.
            is RuleCondition.FieldIs -> context.fields(condition.entityId, condition.fieldId) in condition.values

            is RuleCondition.ProfileIs -> context.profile != null && context.profile in condition.profiles

            is RuleCondition.EnergyIs -> context.energy == condition.energy

            is RuleCondition.AfterTime -> context.now >= condition.time

            is RuleCondition.Completed -> condition.entityId in context.completed

            is RuleCondition.PlaceIs -> context.places.any { it in condition.places }

            is RuleCondition.CalendarEventOn -> condition.day in context.calendarDays

            is RuleCondition.IsClosed -> condition.entityId !in context.openEntities
        }
}

/**
 * Detects loops in the "completed entity" dependencies between rules (spec §3/§4 "prevent loops", ADR 0012).
 * A cycle can never be the first to complete, so the whole group would never fire.
 */
object RuleGraph {
    /** An entity id taking part in a dependency cycle, or null when the graph is acyclic. */
    fun findCycle(rules: Map<String, RuleNode>): String? {
        val visiting = mutableSetOf<String>()
        val done = mutableSetOf<String>()

        fun visit(id: String): String? {
            if (id in visiting) return id
            if (id in done || id !in rules) return null
            visiting += id
            for (dependency in rules.getValue(id).referencedCompletions) {
                if (dependency == id) return id
                visit(dependency)?.let { return it }
            }
            visiting -= id
            done += id
            return null
        }

        return rules.keys.firstNotNullOfOrNull(::visit)
    }

    fun hasCycle(rules: Map<String, RuleNode>): Boolean = findCycle(rules) != null

    /** Every entity id that takes part in a dependency cycle. */
    fun cyclicIds(rules: Map<String, RuleNode>): Set<String> {
        fun reaches(start: String, current: String, seen: MutableSet<String>): Boolean {
            for (dependency in rules[current]?.referencedCompletions.orEmpty()) {
                if (dependency == start) return true
                if (dependency in rules && seen.add(dependency) && reaches(start, dependency, seen)) return true
            }
            return false
        }
        return rules.keys.filterTo(mutableSetOf()) { reaches(it, it, mutableSetOf()) }
    }
}
