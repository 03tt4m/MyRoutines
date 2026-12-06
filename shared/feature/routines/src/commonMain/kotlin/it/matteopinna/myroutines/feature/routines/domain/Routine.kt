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
    /** Set when this routine is a linked copy of another (ADR 0022). */
    val link: RoutineLink? = null,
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

    fun validate(): AppError.Validation? =
        RoutineTrigger.validate(trigger, id) ?: contentProblem() ?: conditionProblem() ?: rulesProblem()

    private fun contentProblem(): AppError.Validation? =
        when {
            title.isBlank() -> {
                invalid("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            steps.any { it.title.isBlank() } -> {
                invalid("steps", "A step has no title", AppError.Validation.Reason.MISSING_TEXT)
            }

            steps.any { (it.minutes ?: 1) !in 1..MAX_STEP_MINUTES } -> {
                invalid("minutes", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            steps.any { !it.isPhase && it.variants.isEmpty() } -> {
                invalid("variants", "Step in no variant", AppError.Validation.Reason.INVALID)
            }

            else -> {
                null
            }
        }

    private fun conditionProblem(): AppError.Validation? {
        val conditional = steps.filter { !it.isPhase && it.requirement == Requirement.CONDITIONAL }
        return when {
            conditional.any { it.condition.isEmpty } -> {
                invalid("condition", "A conditional step has no condition", AppError.Validation.Reason.MISSING_TEXT)
            }

            else -> {
                conditional.firstNotNullOfOrNull { RoutineTrigger.validate(it.condition, id) }
            }
        }
    }

    private fun rulesProblem(): AppError.Validation? =
        when {
            schedule.interval !in 1..RoutineSchedule.maxInterval(schedule.unit) -> {
                invalid("interval", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            completion.needsMinutes && (targetMinutes ?: 0) !in 1..MAX_TARGET_MINUTES -> {
                invalid("target", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            streakRules.grace !in 0..StreakRules.MAX_GRACE ||
                (streakRules.weeklyTarget ?: 1) !in 1..StreakRules.MAX_WEEKLY -> {
                invalid("streak", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                null
            }
        }

    private fun invalid(
        field: String,
        message: String,
        reason: AppError.Validation.Reason,
    ) = AppError.Validation(field, message, reason)

    companion object {
        const val MAX_STEP_MINUTES = 600
        const val MAX_TARGET_MINUTES = 600
    }
}
