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
)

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
    val steps: List<RunStep>,
) {
    private val actualSteps: List<RunStep> get() = steps.filterNot { it.isPhase }

    /** The step guided execution shows: the first one not done or skipped. */
    val current: RunStep? get() = actualSteps.firstOrNull { it.state == StepState.PENDING }

    val doneCount: Int get() = actualSteps.count { it.state == StepState.DONE }

    val stepCount: Int get() = actualSteps.size

    /** Every mandatory step is done: the run counts as completed. */
    val mandatoryDone: Boolean
        get() = actualSteps.none { it.requirement == Requirement.MANDATORY && it.state != StepState.DONE }

    /** Time spent on the routine, pauses excluded. */
    fun activeTimeAt(now: Instant): Duration {
        val end = endedAt ?: pausedAt ?: now
        return (end - startedAt - pause).coerceAtLeast(Duration.ZERO)
    }

    /** When the current step began: the last step closed, or the start of the run. */
    fun currentStepSince(): Instant = steps.mapNotNull { it.doneAt }.maxOrNull()?.takeIf { it > startedAt } ?: startedAt

    /** What finishing now records: completed when the mandatory steps are done, partial otherwise. */
    fun endState(): RunState = if (mandatoryDone) RunState.COMPLETED else RunState.PARTIAL
}
