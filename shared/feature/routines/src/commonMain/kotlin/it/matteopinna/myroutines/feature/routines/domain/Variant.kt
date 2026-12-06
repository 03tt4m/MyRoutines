package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.routine.RoutineTrigger
import kotlin.time.Duration.Companion.minutes

/** Spec §4 Types and templates. The kind only labels the routine for now. */
enum class RoutineKind {
    MORNING,
    EVENING,
    STUDY,
    WORKOUT,
    PREPARATION,
    REVIEW,
    WORK,
    HABIT,
    CHECKLIST,
    CUSTOM,
    ;

    companion object {
        fun fromStorage(value: String): RoutineKind = entries.firstOrNull { it.name == value } ?: CUSTOM
    }
}

/** Spec §4 Variants. Each step says in which variants it appears. */
enum class Variant(
    internal val bit: Int,
) {
    SHORT(1),
    STANDARD(2),
    FULL(4),
    ;

    companion object {
        val ALL: Set<Variant> = entries.toSet()

        fun fromStorage(value: String): Variant = entries.firstOrNull { it.name == value } ?: STANDARD

        fun fromBits(bits: Int): Set<Variant> = entries.filterTo(mutableSetOf()) { bits and it.bit != 0 }

        fun toBits(variants: Set<Variant>): Int = variants.sumOf { it.bit }
    }
}

/**
 * Spec §4 Mandatory steps. Only mandatory steps hold back completion; a recommended step is shown as
 * advised but can be skipped like an optional one. Conditional steps are deferred (ADR 0010).
 */
enum class Requirement {
    MANDATORY,
    RECOMMENDED,
    OPTIONAL,

    /** Mandatory when its condition holds as the run starts, otherwise not needed (ADR 0022). */
    CONDITIONAL,
    ;

    val canSkip: Boolean get() = this == RECOMMENDED || this == OPTIONAL

    companion object {
        fun fromStorage(value: String): Requirement = entries.firstOrNull { it.name == value } ?: MANDATORY
    }
}

/** Spec §4 Completion criteria: when finishing a run counts it as completed rather than partial. */
enum class CompletionRule {
    /** Every mandatory step done (the rule before step 4b). */
    STEPS,

    /** At least the target minutes of active time. */
    TIME,
    STEPS_AND_TIME,

    /** Finishing is enough. */
    MANUAL,
    ;

    val needsMinutes: Boolean get() = this == TIME || this == STEPS_AND_TIME

    companion object {
        fun fromStorage(value: String): CompletionRule = entries.firstOrNull { it.name == value } ?: STEPS
    }
}

/** Spec §4 Frequency/streaks: what keeps the streaks going. */
data class StreakRules(
    /** Planned days missed in a row that do not break the streak. */
    val grace: Int = 0,
    /** Runs per week for the weekly streak; null means no weekly target. */
    val weeklyTarget: Int? = null,
) {
    companion object {
        const val MAX_GRACE = 7
        const val MAX_WEEKLY = 21
    }
}

data class RoutineStep(
    val id: String,
    val title: String,
    val isPhase: Boolean = false,
    val requirement: Requirement = Requirement.MANDATORY,
    val minutes: Int? = null,
    val variants: Set<Variant> = Variant.ALL,
    /** When a [Requirement.CONDITIONAL] step is needed (ADR 0022). */
    val condition: RoutineTrigger = RoutineTrigger(),
    /** In a linked copy, the step of the source this one came from; null for the copy's own steps. */
    val sourceStepId: String? = null,
) {
    companion object {
        /** Prefix of the temporary ids of steps not saved yet. */
        const val NEW_ID_PREFIX = "new-"
    }
}
