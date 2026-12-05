package it.matteopinna.myroutines.feature.routines.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Step 4b: completion rules, streak rules, reshaping a run and saving it back to the template. */
abstract class RoutineEngineFixture {
    // 2026-11-23 is a Monday.
    internal val monday = LocalDate(2026, 11, 23)

    internal val start = Instant.fromEpochMilliseconds(1_800_000_000_000)

    internal fun day(offset: Int) = monday.plus(DatePeriod(days = offset))

    internal fun runStep(
        id: String,
        stepId: String?,
        state: StepState = StepState.PENDING,
        requirement: Requirement = Requirement.MANDATORY,
        isPhase: Boolean = false,
        title: String = id,
    ) = RunStep(id, stepId, title, isPhase, requirement, null, state, null)

    internal fun run(
        steps: List<RunStep>,
        state: RunState = RunState.RUNNING,
        variant: Variant = Variant.STANDARD,
        day: LocalDate = monday,
        minutes: Int = 0,
        removed: List<RunStep> = emptyList(),
    ) = RoutineRun(
        id = "run",
        routineId = "r",
        title = "Mattina",
        variant = variant,
        source = RunSource.PLANNED,
        day = day,
        state = state,
        startedAt = start,
        endedAt = if (state.isActive) null else start + minutes.minutes,
        pausedAt = null,
        pause = Duration.ZERO,
        notes = "",
        steps = steps,
        removed = removed,
    )
}
