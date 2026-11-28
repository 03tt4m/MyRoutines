package it.matteopinna.myroutines.core.routine

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.rule.RuleContext
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Variant levels shared between Routines and Planner (spec §4, ADR 0002). */
enum class RoutineVariant(
    val bit: Int,
) {
    SHORT(1),
    STANDARD(2),
    FULL(4),
    ;

    companion object {
        fun fromStorage(value: String?): RoutineVariant = entries.firstOrNull { it.name == value } ?: STANDARD
    }
}

/**
 * One routine planned or active on a day, with the duration of each variant that has steps
 * (preferring habitual duration from history when available, otherwise the sum of step estimates).
 */
data class RoutinePlanCandidate(
    val routineId: String,
    val title: String,
    val kind: String,
    val preferredMinute: Int?,
    val defaultVariant: RoutineVariant,
    val variants: Map<RoutineVariant, Int?>,
    val activeRunId: String? = null,
    val activeVariant: RoutineVariant? = null,
    val doneOnDay: Boolean = false,
) {
    val availableVariants: Set<RoutineVariant> get() = variants.keys

    fun minutesFor(variant: RoutineVariant): Int? = variants[variant]
}

/**
 * Implemented by `feature/routines` and read by `feature/calendar`'s Planner (ADR 0002), so neither
 * feature module depends on the other.
 */
interface RoutineSignals {
    /** Routines due on [day] (schedule or a firing trigger), plus any active run on today. */
    fun observePlannedOn(day: LocalDate, context: RuleContext): Flow<List<RoutinePlanCandidate>>

    /** Starts [routineId] in [variant] and returns the new run id. */
    suspend fun start(routineId: String, variant: RoutineVariant): Outcome<String>
}
