package it.matteopinna.myroutines.core.routine

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.core.rule.RuleOperator

/** How the conditions of a trigger combine (spec §4 Scheduling/triggers). Nested groups are deferred. */
enum class TriggerMode {
    ALL,
    ANY,
}

/**
 * Day profile names a [RuleCondition.ProfileIs] can match. Mirrors `feature/calendar`'s `DayProfile`
 * (kept in sync by name) so this contract stays in `shared/core` without depending on that module (ADR 0002).
 */
object RoutineTriggerProfiles {
    val ALL: List<String> = listOf("NORMAL", "STUDY", "WORKOUT", "FREE", "RECOVERY", "LOW_TIME", "TRAVEL")
}

/**
 * When a routine is due beyond its weekly/day schedule (spec §4 Scheduling/triggers, ADR 0011, ADR 0012).
 * The conditions are the unified [RuleCondition]s; a trigger uses only the day signals and other routines
 * ([isSupported]). An empty trigger never matches, so a routine without a trigger keeps following its schedule.
 */
data class RoutineTrigger(
    val mode: TriggerMode = TriggerMode.ALL,
    val conditions: List<RuleCondition> = emptyList(),
) {
    val isEmpty: Boolean get() = conditions.isEmpty()

    /** The trigger as one rule tree, null when there are no conditions. */
    fun toRuleNode(): RuleNode? = RuleNode.of(conditions, mode.toRuleOperator())

    fun matches(context: RuleContext): Boolean {
        val node = toRuleNode() ?: return false
        return RuleEvaluator.isSatisfied(node, context)
    }

    private fun TriggerMode.toRuleOperator(): RuleOperator =
        when (this) {
            TriggerMode.ALL -> RuleOperator.AND
            TriggerMode.ANY -> RuleOperator.OR
        }

    /** Routines whose completion this trigger depends on, for loop prevention. */
    val referencedRoutineIds: Set<String>
        get() = toRuleNode()?.referencedCompletions.orEmpty()

    /** The mode as stored in `routine.trigger_mode`. */
    fun storedMode(): String = mode.name

    /**
     * The trigger as stored in `routine.trigger_conditions`: the unified [RuleNode] (JSON via
     * [RuleNodeCodec]), empty when there is no trigger (ADR 0012).
     */
    fun storedConditions(): String = RuleNodeCodec.encode(toRuleNode())

    companion object {
        /** The condition types a routine trigger can use: day signals and other routines. */
        fun isSupported(condition: RuleCondition): Boolean =
            when (condition) {
                is RuleCondition.ProfileIs,
                is RuleCondition.EnergyIs,
                is RuleCondition.AfterTime,
                is RuleCondition.Completed,
                is RuleCondition.PlaceIs,
                is RuleCondition.CalendarEventOn,
                -> true

                is RuleCondition.StateIs, is RuleCondition.FieldIs, is RuleCondition.IsClosed -> false
            }

        /** A routine may not trigger on its own completion (a direct loop) nor use task-only conditions. */
        fun validate(trigger: RoutineTrigger, selfId: String): AppError.Validation? =
            when {
                trigger.conditions.any { !isSupported(it) } -> {
                    AppError.Validation("trigger", "Unsupported trigger condition", AppError.Validation.Reason.INVALID)
                }

                selfId.isNotEmpty() && selfId in trigger.referencedRoutineIds -> {
                    AppError.Validation(
                        "trigger",
                        "A routine cannot trigger on its own completion",
                        AppError.Validation.Reason.CYCLE,
                    )
                }

                else -> {
                    null
                }
            }

        /**
         * Whether [conditions] read as a trigger without losing anything: no condition this version does not know,
         * no negation, no nested group. A rule written by a newer app fails this (E-A7-1).
         */
        fun readsWhole(conditions: String?): Boolean {
            if (conditions.isNullOrBlank()) return true
            return when (val node = RuleNodeCodec.decode(conditions)) {
                null, is RuleNode.Not -> false
                is RuleNode.Leaf -> isSupported(node.condition)
                is RuleNode.Group -> node.children.all { it is RuleNode.Leaf && isSupported(it.condition) }
            }
        }

        /** From the `routine` columns `trigger_mode` and `trigger_conditions` (a serialized [RuleNode]). */
        @Suppress("UNUSED_PARAMETER")
        fun fromStorage(mode: String?, conditions: String?): RoutineTrigger =
            RuleNodeCodec.decode(conditions)?.toTrigger() ?: RoutineTrigger()

        private fun RuleNode.toTrigger(): RoutineTrigger =
            when (this) {
                is RuleNode.Leaf -> {
                    RoutineTrigger(TriggerMode.ALL, listOf(condition).filter(::isSupported))
                }

                is RuleNode.Group -> {
                    RoutineTrigger(
                        mode = if (operator == RuleOperator.OR) TriggerMode.ANY else TriggerMode.ALL,
                        conditions =
                            children
                                .mapNotNull { (it as? RuleNode.Leaf)?.condition }
                                .filter(::isSupported),
                    )
                }

                is RuleNode.Not -> {
                    RoutineTrigger()
                }
            }
    }
}

/** The triggers of several routines as rule trees, for [it.matteopinna.myroutines.core.rule.RuleGraph]. */
fun Map<String, RoutineTrigger>.asRules(): Map<String, RuleNode> =
    mapNotNull { (id, trigger) -> trigger.toRuleNode()?.let { id to it } }.toMap()
