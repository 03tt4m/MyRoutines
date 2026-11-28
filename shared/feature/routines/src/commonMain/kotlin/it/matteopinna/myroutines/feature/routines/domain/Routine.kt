package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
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
    ;

    val canSkip: Boolean get() = this != MANDATORY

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
)

/** A routine template (spec §4). Runs copy its steps, so editing it never changes past runs. */
data class Routine(
    val id: String,
    val title: String,
    val kind: RoutineKind = RoutineKind.CUSTOM,
    val notes: String = "",
    /** When it is planned. No weekdays and a weekly unit: only started by hand. */
    val schedule: RoutineSchedule = RoutineSchedule(),
    val preferredTime: LocalTime? = null,
    val defaultVariant: Variant = Variant.STANDARD,
    val steps: List<RoutineStep> = emptyList(),
    val completion: CompletionRule = CompletionRule.STEPS,
    /** Minutes for [CompletionRule.TIME] and [CompletionRule.STEPS_AND_TIME]. */
    val targetMinutes: Int? = null,
    val streakRules: StreakRules = StreakRules(),
    /** Extra "due" conditions beyond the schedule (spec §4 Scheduling/triggers, ADR 0011). */
    val trigger: RoutineTrigger = RoutineTrigger(),
    /** Template version, raised at every save; a run remembers the one it started from. */
    val version: Long = 0,
) {
    /** The weekdays of a weekly schedule; kept as a shortcut for labels. */
    val days: Set<DayOfWeek> get() = schedule.days

    fun isPlannedOn(day: LocalDate): Boolean = schedule.isPlannedOn(day)

    /**
     * Whether the routine is due on [day]: the weekly/day schedule, or a trigger that fires (spec §4
     * Scheduling/triggers, ADR 0011). An empty trigger never fires, so this equals [isPlannedOn] then.
     */
    fun isDueOn(day: LocalDate, context: RuleContext): Boolean =
        schedule.isPlannedOn(day) || trigger.matches(context)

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

    /** Active time the completion rule asks for, if any. */
    val targetTime: Duration? get() = targetMinutes?.takeIf { completion.needsMinutes }?.minutes

    fun validate(): AppError.Validation? {
        RoutineTrigger.validate(trigger, id)?.let { return it }
        return when {
            title.isBlank() -> {
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            steps.any { it.title.isBlank() } -> {
                AppError.Validation("steps", "A step has no title", AppError.Validation.Reason.MISSING_TEXT)
            }

            steps.any { (it.minutes ?: 1) !in 1..MAX_STEP_MINUTES } -> {
                AppError.Validation("minutes", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            steps.any { !it.isPhase && it.variants.isEmpty() } -> {
                AppError.Validation("variants", "Step in no variant", AppError.Validation.Reason.INVALID)
            }

            schedule.interval !in 1..RoutineSchedule.maxInterval(schedule.unit) -> {
                AppError.Validation("interval", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            completion.needsMinutes && (targetMinutes ?: 0) !in 1..MAX_TARGET_MINUTES -> {
                AppError.Validation("target", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            streakRules.grace !in 0..StreakRules.MAX_GRACE ||
                (streakRules.weeklyTarget ?: 1) !in 1..StreakRules.MAX_WEEKLY -> {
                AppError.Validation("streak", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                null
            }
        }
    }

    companion object {
        const val MAX_STEP_MINUTES = 600
        const val MAX_TARGET_MINUTES = 600
    }
}
