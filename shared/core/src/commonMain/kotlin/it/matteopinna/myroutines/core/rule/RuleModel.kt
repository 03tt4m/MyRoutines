package it.matteopinna.myroutines.core.rule

import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** How the children of a [RuleNode.Group] combine (spec §3/§4, ADR 0012). */
enum class RuleOperator {
    AND,
    OR,
    ;

    companion object {
        fun fromStorage(value: String?): RuleOperator = if (value == OR.name) OR else AND
    }
}

/**
 * One condition of the unified rule engine (ADR 0012). Expressed with `shared/core` values only, so no
 * feature depends on another (ADR 0002). The day profile and the entity state are matched by name because
 * their enums live in feature modules; [RuleContext] carries the actual values.
 */
sealed interface RuleCondition {
    /** The entity (task/routine) is in [state] (matched by name). */
    data class StateIs(
        val entityId: String,
        val state: String,
    ) : RuleCondition

    /** The custom field [fieldId] of [entityId] is one of [values]. */
    data class FieldIs(
        val entityId: String,
        val fieldId: String,
        val values: Set<String>,
    ) : RuleCondition

    /** The day profile (name of the calendar's `DayProfile`) is one of [profiles]. */
    data class ProfileIs(
        val profiles: Set<String>,
    ) : RuleCondition

    /** The user's energy today is exactly [energy]. */
    data class EnergyIs(
        val energy: Energy,
    ) : RuleCondition

    /** The current time is at or after [time]. */
    data class AfterTime(
        val time: LocalTime,
    ) : RuleCondition

    /** The entity [entityId] was completed. */
    data class Completed(
        val entityId: String,
    ) : RuleCondition

    /** The user is in one of [places] (names, spec §3 Context/energy). */
    data class PlaceIs(
        val places: Set<String>,
    ) : RuleCondition

    /** An event (internal or Google) exists on [day]. */
    data class CalendarEventOn(
        val day: LocalDate,
    ) : RuleCondition

    /** The entity [entityId] is not open (closed: completed, cancelled or archived). */
    data class IsClosed(
        val entityId: String,
    ) : RuleCondition
}

/** A node of a rule tree: a single condition, or a group combining children with AND/OR (nested). */
sealed interface RuleNode {
    data class Leaf(
        val condition: RuleCondition,
        /** Optional generic metadata (e.g. a dependency kind); ignored by the evaluator. */
        val tag: String? = null,
    ) : RuleNode

    data class Group(
        val operator: RuleOperator,
        val children: List<RuleNode>,
    ) : RuleNode

    data class Not(
        val child: RuleNode,
    ) : RuleNode

    /** Entities whose completion this node depends on, for loop prevention. */
    val referencedCompletions: Set<String>
        get() =
            when (this) {
                is Leaf -> (condition as? RuleCondition.Completed)?.entityId?.let(::setOf).orEmpty()
                is Group -> children.flatMapTo(mutableSetOf()) { it.referencedCompletions }
                is Not -> child.referencedCompletions
            }

    companion object {
        fun leaf(condition: RuleCondition): RuleNode = Leaf(condition)

        /** A flat list of conditions under one operator (null when empty, a leaf when one). */
        fun of(conditions: List<RuleCondition>, operator: RuleOperator): RuleNode? {
            if (conditions.isEmpty()) return null
            val leaves = conditions.map(::Leaf)
            return if (leaves.size == 1) leaves.first() else Group(operator, leaves)
        }
    }
}

/** The signals a rule is evaluated against (ADR 0012). All families read from here. */
data class RuleContext(
    val now: LocalTime,
    val today: LocalDate? = null,
    val profile: String? = null,
    val energy: Energy? = null,
    val places: Set<String> = emptySet(),
    /** Entity id to its state name. */
    val states: Map<String, String> = emptyMap(),
    /** Reads a custom field value of an entity (null when unknown). */
    val fields: (String, String) -> String? = { _, _ -> null },
    /** Entities completed on [today]. */
    val completed: Set<String> = emptySet(),
    /** Days that have an event. */
    val calendarDays: Set<LocalDate> = emptySet(),
    /** Entities that are open (not closed). */
    val openEntities: Set<String> = emptySet(),
)
