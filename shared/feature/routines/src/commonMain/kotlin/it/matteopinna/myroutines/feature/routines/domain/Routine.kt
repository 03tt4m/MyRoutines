package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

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

enum class Requirement {
    MANDATORY,
    OPTIONAL,
    ;

    companion object {
        fun fromStorage(value: String): Requirement = if (value == OPTIONAL.name) OPTIONAL else MANDATORY
    }
}

data class RoutineStep(
    val id: String,
    val title: String,
    val isPhase: Boolean = false,
    val requirement: Requirement = Requirement.MANDATORY,
    val minutes: Int? = null,
    val variants: Set<Variant> = Variant.ALL,
)

/** A routine template (spec §4). Runs copy its steps, so editing it never changes past runs. */
data class Routine(
    val id: String,
    val title: String,
    val kind: RoutineKind = RoutineKind.CUSTOM,
    val notes: String = "",
    /** Days it is planned on. Empty: only started by hand. */
    val days: Set<DayOfWeek> = emptySet(),
    val preferredTime: LocalTime? = null,
    val defaultVariant: Variant = Variant.STANDARD,
    val steps: List<RoutineStep> = emptyList(),
) {
    fun isPlannedOn(day: DayOfWeek): Boolean = day in days

    /** The steps a run of [variant] starts with. A phase stays only if one of its steps does. */
    fun stepsFor(variant: Variant): List<RoutineStep> {
        val kept = steps.filter { it.isPhase || variant in it.variants }
        return kept.filterIndexed { index, step ->
            !step.isPhase || kept.drop(index + 1).takeWhile { !it.isPhase }.isNotEmpty()
        }
    }

    /** Planned minutes for [variant], when every step has an estimate; null otherwise. */
    fun minutesFor(variant: Variant): Int? {
        val actual = stepsFor(variant).filterNot { it.isPhase }
        if (actual.isEmpty() || actual.any { it.minutes == null }) return null
        return actual.sumOf { it.minutes ?: 0 }
    }

    fun validate(): AppError.Validation? =
        when {
            title.isBlank() -> AppError.Validation("title", "Title is empty")
            steps.any { it.title.isBlank() } -> AppError.Validation("steps", "A step has no title")
            steps.any { (it.minutes ?: 1) !in 1..MAX_STEP_MINUTES } -> AppError.Validation("minutes", "Out of range")
            steps.any { !it.isPhase && it.variants.isEmpty() } -> AppError.Validation("variants", "Step in no variant")
            else -> null
        }

    companion object {
        const val MAX_STEP_MINUTES = 600
    }
}

/** Bitmask used in storage: Monday = 1 ... Sunday = 64. */
internal fun Set<DayOfWeek>.toBits(): Int = sumOf { 1 shl it.ordinal }

internal fun daysFromBits(bits: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) {
        bits and
            (1 shl it.ordinal) !=
            0
    }
