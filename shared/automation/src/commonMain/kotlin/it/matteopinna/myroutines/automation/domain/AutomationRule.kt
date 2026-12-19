package it.matteopinna.myroutines.automation.domain

import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import kotlinx.datetime.DayOfWeek
import kotlin.time.Instant

/** What starts a rule. */
enum class TriggerType {
    AT_TIME,
    TASK_COMPLETED,
    ROUTINE_COMPLETED,
    TIMER_FINISHED,

    /** A calendar event starts; the target is a word its title must contain. */
    EVENT_STARTED,

    /** The user marks a place for today in the Planner; the target is the place. */
    PLACE_SELECTED,
    ;

    companion object {
        fun fromStorage(value: String): TriggerType = entries.firstOrNull { it.name == value } ?: AT_TIME
    }
}

data class AutomationTrigger(
    val type: TriggerType = TriggerType.AT_TIME,
    /**
     * The routine for [TriggerType.ROUTINE_COMPLETED], the template the task was made from for
     * [TriggerType.TASK_COMPLETED] (ADR 0043), the word for [TriggerType.EVENT_STARTED], the place for
     * [TriggerType.PLACE_SELECTED]; empty for any, except for the place.
     */
    val targetId: String = "",
    /** Minutes after midnight, for [TriggerType.AT_TIME]. */
    val minute: Int? = null,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
)

/** A rule: when [trigger] happens and [conditions] hold, run [actions] (spec §13, ADR 0023). */
data class AutomationRule(
    val id: String,
    val name: String,
    val trigger: AutomationTrigger = AutomationTrigger(minute = DEFAULT_MINUTE),
    val conditions: RoutineTrigger = RoutineTrigger(),
    val actions: List<AutomationAction> = emptyList(),
    val enabled: Boolean = true,
    /** Ask before running. Always on while the rule changes data unless the user turns it off. */
    val confirm: Boolean = true,
    /** The device that runs the rule; null for rules that only notify, which run everywhere. */
    val deviceId: String? = null,
    val updatedAt: Instant = Instant.fromEpochMilliseconds(0),
    /**
     * Written by a newer version with conditions or actions this one does not read: it never runs here, and a
     * save keeps its stored conditions and actions as they are (E-A7-1).
     */
    val unreadable: Boolean = false,
) {
    val changesData: Boolean get() = actions.any { it.type.changesData }

    /** Null when the rule can be saved; otherwise what is missing. */
    fun problem(): RuleProblem? =
        when {
            name.isBlank() -> {
                RuleProblem.NO_NAME
            }

            actions.isEmpty() || actions.any { !it.isComplete } -> {
                RuleProblem.NO_ACTION
            }

            trigger.type == TriggerType.AT_TIME && (trigger.minute == null || trigger.days.isEmpty()) -> {
                RuleProblem.NO_TIME
            }

            trigger.type == TriggerType.PLACE_SELECTED && trigger.targetId.isEmpty() -> {
                RuleProblem.NO_PLACE
            }

            else -> {
                null
            }
        }

    companion object {
        const val DEFAULT_MINUTE = 8 * 60

        /** A rule may run this many times a day: a guard against anything that fires in a loop. */
        const val MAX_RUNS_PER_DAY = 20
    }
}

enum class RuleProblem { NO_NAME, NO_ACTION, NO_TIME, NO_PLACE }

enum class RunStatus {
    DONE,
    PENDING,
    IGNORED,
    SKIPPED,
    FAILED,
    ;

    companion object {
        fun fromStorage(value: String): RunStatus = entries.firstOrNull { it.name == value } ?: FAILED
    }
}

/** One thing a rule did, or waits to do, on this device. */
data class AutomationRun(
    val id: String,
    val ruleId: String,
    val at: Instant,
    val status: RunStatus,
    val detail: String,
)
