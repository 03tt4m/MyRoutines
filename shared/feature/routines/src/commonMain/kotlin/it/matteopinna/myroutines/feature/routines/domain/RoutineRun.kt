package it.matteopinna.myroutines.feature.routines.domain

import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Instant

enum class RunSource { PLANNED, SPONTANEOUS }

enum class RunState {
    RUNNING,
    PAUSED,
    COMPLETED,
    PARTIAL,
    SKIPPED,
    ABANDONED,
    ;

    val isActive: Boolean get() = this == RUNNING || this == PAUSED

    companion object {
        fun fromStorage(value: String): RunState = entries.firstOrNull { it.name == value } ?: ABANDONED
    }
}

enum class StepState {
    PENDING,
    DONE,
    SKIPPED,
    ;

    companion object {
        fun fromStorage(value: String): StepState = entries.firstOrNull { it.name == value } ?: PENDING
    }
}

data class RunStep(
    val id: String,
    val stepId: String?,
    val title: String,
    val isPhase: Boolean,
    val requirement: Requirement,
    val minutes: Int?,
    val state: StepState,
    val doneAt: Instant?,
) {
    /** A conditional step whose condition did not hold: it came into the run already skipped (ADR 0022). */
    val notNeeded: Boolean get() =
        requirement == Requirement.CONDITIONAL && state == StepState.SKIPPED &&
            doneAt == null

    /** Nothing was done with it yet, so a change of variant or template may still take it out. */
    val isUntouched: Boolean get() = state == StepState.PENDING || notNeeded

    /** Finishing now would leave something required undone. */
    val isMissing: Boolean
        get() =
            when (requirement) {
                Requirement.MANDATORY -> state != StepState.DONE
                Requirement.CONDITIONAL -> state == StepState.PENDING
                Requirement.RECOMMENDED, Requirement.OPTIONAL -> false
            }
}

/** One execution of a routine (spec §4 Instance/history). */
data class RoutineRun(
    val id: String,
    val routineId: String,
    val title: String,
    val variant: Variant,
    val source: RunSource,
    val day: LocalDate,
    val state: RunState,
    val startedAt: Instant,
    val endedAt: Instant?,
    val pausedAt: Instant?,
    val pause: Duration,
    val notes: String,
    /** Live steps in order; steps removed from this run are in [removed]. */
    val steps: List<RunStep>,
    /** Template version the steps were taken from; null for runs started before step 4b. */
    val templateVersion: Long? = null,
    val removed: List<RunStep> = emptyList(),
    /** What was declared when finishing. */
    val declared: RunDeclaration = RunDeclaration(),
) {
    private val actualSteps: List<RunStep> get() = steps.filterNot { it.isPhase }

    /** The step guided execution shows: the first one not done or skipped. */
    val current: RunStep? get() = actualSteps.firstOrNull { it.state == StepState.PENDING }

    val doneCount: Int get() = actualSteps.count { it.state == StepState.DONE }

    /** Something was marked, done or skipped: a run in progress without it counts as never started. */
    val isStarted: Boolean get() = actualSteps.any { !it.isUntouched }

    val stepCount: Int get() = actualSteps.size

    /** Time spent on the routine, pauses excluded. */
    fun activeTimeAt(now: Instant): Duration {
        val end = endedAt ?: pausedAt ?: now
        return (end - startedAt - pause).coerceAtLeast(Duration.ZERO)
    }

    /** When the current step began: the last step closed, or the start of the run. */
    fun currentStepSince(): Instant = steps.mapNotNull { it.doneAt }.maxOrNull()?.takeIf { it > startedAt } ?: startedAt

    /** Steps not marked optional that are still not done: named when finishing. */
    val leftOut: List<RunStep>
        get() =
            actualSteps.filter {
                it.requirement != Requirement.OPTIONAL && it.state != StepState.DONE && !it.notNeeded
            }

    /** Mandatory steps not done yet. */
    val missingMandatory: Int
        get() = actualSteps.count { it.isMissing }

    /** What finishing at [now] records under [routine]'s completion rule (spec §4 Completion criteria). */
    fun verdict(
        routine: Routine?,
        now: Instant,
        declaration: RunDeclaration = declared,
    ): RunVerdict {
        val rule = routine?.completion ?: CompletionRule.STEPS
        val missingSteps = if (Criterion.STEPS in rule.criteria) missingMandatory else 0
        val target = routine?.targetTime
        val missingTime =
            if (target == null) Duration.ZERO else (target - activeTimeAt(now)).coerceAtLeast(Duration.ZERO)
        val wanted = routine?.targetQuantity?.takeIf { rule.needsQuantity } ?: 0
        val missingQuantity = (wanted - (declaration.quantity ?: 0)).coerceAtLeast(0)
        val missingResult = rule.needsResult && declaration.resultReached != true
        val met =
            rule.criteria.map {
                when (it) {
                    Criterion.STEPS -> missingSteps == 0
                    Criterion.TIME -> missingTime == Duration.ZERO
                    Criterion.QUANTITY -> missingQuantity == 0
                    Criterion.RESULT -> !missingResult
                }
            }
        val complete = met.isEmpty() || if (rule.anyOf) met.any { it } else met.all { it }
        val state = if (complete) RunState.COMPLETED else RunState.PARTIAL
        return RunVerdict(state, missingSteps, missingTime, missingQuantity, missingResult)
    }
}

/** What the user says when finishing a run; null when not asked or not answered. */
data class RunDeclaration(
    val quantity: Int? = null,
    val resultReached: Boolean? = null,
)

/** The outcome of finishing a run, with what is missing for it to count as completed. */
data class RunVerdict(
    val state: RunState,
    val missingSteps: Int,
    val missingTime: Duration,
    val missingQuantity: Int = 0,
    val missingResult: Boolean = false,
)
