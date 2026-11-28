package it.matteopinna.myroutines.core.routine

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.rule.RuleOperator
import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** How the conditions of a trigger combine (spec §4 Scheduling/triggers). Nested groups are deferred. */
enum class TriggerMode {
    ALL,
    ANY,
    ;

    companion object {
        fun fromStorage(value: String?): TriggerMode = if (value == ANY.name) ANY else ALL
    }
}

/**
 * Day profile names a [RoutineCondition.ProfileIs] can match. Mirrors `feature/calendar`'s `DayProfile`
 * (kept in sync by name) so this contract stays in `shared/core` without depending on that module (ADR 0002).
 */
object RoutineTriggerProfiles {
    val ALL: List<String> = listOf("NORMAL", "STUDY", "WORKOUT", "FREE", "RECOVERY", "LOW_TIME", "TRAVEL")
}

/**
 * One condition of a routine trigger (spec §4). Every type is expressed with `shared/core` values, so the
 * contract stays shared and no feature module depends on another (ADR 0002, ADR 0011). The day profile is
 * matched by name because the `DayProfile` enum lives in `feature/calendar`.
 */
sealed interface RoutineCondition {
    /** The day profile (name of the calendar's `DayProfile`) is one of [profiles]. */
    data class ProfileIs(
        val profiles: Set<String>,
    ) : RoutineCondition

    /** The user's energy today is exactly [energy]. */
    data class EnergyIs(
        val energy: Energy,
    ) : RoutineCondition

    /** Another routine was completed on the day. */
    data class RoutineCompleted(
        val routineId: String,
    ) : RoutineCondition

    /** The current time is at or after [time]. */
    data class AfterTime(
        val time: LocalTime,
    ) : RoutineCondition

    /** The user is in one of [places] (names, spec §3 Context/energy). */
    data class PlaceIs(
        val places: Set<String>,
    ) : RoutineCondition

    /** An event (internal or Google) exists on [day]. */
    data class CalendarEventOn(
        val day: LocalDate,
    ) : RoutineCondition
}

/**
 * When a routine is due beyond its weekly/day schedule (spec §4 Scheduling/triggers, ADR 0011). Evaluated
 * against a [RoutineTriggerContext]; an empty trigger never matches, so a routine without a trigger keeps
 * following its schedule only.
 */
data class RoutineTrigger(
    val mode: TriggerMode = TriggerMode.ALL,
    val conditions: List<RoutineCondition> = emptyList(),
) {
    val isEmpty: Boolean get() = conditions.isEmpty()

    fun matches(context: RoutineTriggerContext): Boolean {
        if (conditions.isEmpty()) return false
        val node = RuleNode.of(conditions.map(::toRuleCondition), mode.toRuleOperator()) ?: return false
        return RuleEvaluator.isSatisfied(
            node,
            RuleContext(
                now = context.now,
                today = context.today,
                profile = context.profile,
                energy = context.energy,
                completed = context.completedRoutineIds,
                places = context.places,
                calendarDays = context.calendarDays,
            ),
        )
    }

    private fun toRuleCondition(condition: RoutineCondition): RuleCondition =
        when (condition) {
            is RoutineCondition.ProfileIs -> RuleCondition.ProfileIs(condition.profiles)
            is RoutineCondition.EnergyIs -> RuleCondition.EnergyIs(condition.energy)
            is RoutineCondition.AfterTime -> RuleCondition.AfterTime(condition.time)
            is RoutineCondition.RoutineCompleted -> RuleCondition.Completed(condition.routineId)
            is RoutineCondition.PlaceIs -> RuleCondition.PlaceIs(condition.places)
            is RoutineCondition.CalendarEventOn -> RuleCondition.CalendarEventOn(condition.day)
        }

    private fun TriggerMode.toRuleOperator(): RuleOperator =
        when (this) {
            TriggerMode.ALL -> RuleOperator.AND
            TriggerMode.ANY -> RuleOperator.OR
        }

    /** Routines whose completion this trigger depends on, for loop prevention. */
    val referencedRoutineIds: Set<String>
        get() =
            conditions.mapNotNullTo(mutableSetOf()) {
                (it as? RoutineCondition.RoutineCompleted)?.routineId
            }

    /** The mode as stored in `routine.trigger_mode`. */
    fun storedMode(): String = mode.name

    /**
     * The conditions as stored in `routine.trigger_conditions`: entries joined by `;`, each `TYPE:argument`
     * (profiles comma-separated). Empty means no trigger. Types: P profile, E energy, R routine, T time.
     */
    fun storedConditions(): String =
        conditions.joinToString(";") { condition ->
            when (condition) {
                is RoutineCondition.ProfileIs -> "P:" + condition.profiles.joinToString(",")
                is RoutineCondition.EnergyIs -> "E:" + condition.energy.name
                is RoutineCondition.RoutineCompleted -> "R:" + condition.routineId
                is RoutineCondition.AfterTime -> "T:" + condition.time.toString()
                is RoutineCondition.PlaceIs -> "H:" + condition.places.joinToString(",")
                is RoutineCondition.CalendarEventOn -> "D:" + condition.day.toString()
            }
        }

    companion object {
        /** A routine may not trigger on its own completion (a direct loop). */
        fun validate(trigger: RoutineTrigger, selfId: String): AppError.Validation? =
            if (selfId.isNotEmpty() && selfId in trigger.referencedRoutineIds) {
                AppError.Validation("trigger", "A routine cannot trigger on its own completion")
            } else {
                null
            }

        /** From the `routine` columns `trigger_mode` and `trigger_conditions`. */
        fun fromStorage(mode: String?, conditions: String?): RoutineTrigger =
            RoutineTrigger(
                mode = TriggerMode.fromStorage(mode),
                conditions =
                    conditions
                        .orEmpty()
                        .split(';')
                        .mapNotNull(::decodeCondition),
            )

        private fun decodeCondition(entry: String): RoutineCondition? {
            val trimmed = entry.trim()
            if (trimmed.isEmpty()) return null
            val separator = trimmed.indexOf(':')
            if (separator <= 0) return null
            val type = trimmed.substring(0, separator)
            val argument = trimmed.substring(separator + 1)
            return when (type) {
                "P" -> {
                    argument
                        .split(',')
                        .mapNotNullTo(mutableSetOf()) { it.trim().takeIf(String::isNotEmpty) }
                        .let { if (it.isEmpty()) null else RoutineCondition.ProfileIs(it) }
                }

                "E" -> {
                    Energy.fromStorage(argument)?.let(RoutineCondition::EnergyIs)
                }

                "R" -> {
                    argument.takeIf(String::isNotEmpty)?.let(RoutineCondition::RoutineCompleted)
                }

                "T" -> {
                    runCatching { LocalTime.parse(argument) }.getOrNull()?.let(RoutineCondition::AfterTime)
                }

                "H" -> {
                    argument
                        .split(',')
                        .mapNotNullTo(mutableSetOf()) { it.trim().takeIf(String::isNotEmpty) }
                        .let { if (it.isEmpty()) null else RoutineCondition.PlaceIs(it) }
                }

                "D" -> {
                    runCatching { LocalDate.parse(argument) }.getOrNull()?.let(RoutineCondition::CalendarEventOn)
                }

                else -> {
                    null
                }
            }
        }
    }
}

/** The signals a trigger is evaluated against on a given day (spec §4). */
data class RoutineTriggerContext(
    val now: LocalTime,
    val today: LocalDate? = null,
    val profile: String? = null,
    val energy: Energy? = null,
    val completedRoutineIds: Set<String> = emptySet(),
    /** Where the user is today (names, spec §3 Context/energy). */
    val places: Set<String> = emptySet(),
    /** Days that have an event. */
    val calendarDays: Set<LocalDate> = emptySet(),
)

/**
 * Detects loops in the "completed routine" dependencies between triggers (spec §4 "prevent loops", ADR 0011).
 * A cycle means no routine in it can ever be the first to complete, so the whole group would never fire.
 */
object RoutineTriggerGraph {
    /** A routine id taking part in a dependency cycle, or null when the graph is acyclic. */
    fun findCycle(triggers: Map<String, RoutineTrigger>): String? {
        val visiting = mutableSetOf<String>()
        val done = mutableSetOf<String>()

        fun visit(id: String): String? {
            if (id in visiting) return id
            if (id in done || id !in triggers) return null
            visiting += id
            for (dependency in triggers.getValue(id).referencedRoutineIds) {
                if (dependency == id) return id
                visit(dependency)?.let { return it }
            }
            visiting -= id
            done += id
            return null
        }

        return triggers.keys.firstNotNullOfOrNull(::visit)
    }

    fun hasCycle(triggers: Map<String, RoutineTrigger>): Boolean = findCycle(triggers) != null

    /**
     * Every routine id that takes part in a dependency cycle. Such a routine can never be the first to
     * complete, so its trigger must not fire (spec §4 "prevent loops"); it falls back to its schedule.
     */
    fun cyclicIds(triggers: Map<String, RoutineTrigger>): Set<String> {
        fun reaches(start: String, current: String, seen: MutableSet<String>): Boolean {
            for (dependency in triggers[current]?.referencedRoutineIds.orEmpty()) {
                if (dependency == start) return true
                if (dependency in triggers && seen.add(dependency) && reaches(start, dependency, seen)) return true
            }
            return false
        }
        return triggers.keys.filterTo(mutableSetOf()) { reaches(it, it, mutableSetOf()) }
    }
}
