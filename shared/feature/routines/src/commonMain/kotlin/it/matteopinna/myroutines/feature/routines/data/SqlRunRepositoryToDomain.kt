package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.Routine_run_step
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Pause so far, including the one in progress. */
internal fun Routine_run.pauseUntil(now: Long): Long = pause_ms + (paused_at?.let { now - it } ?: 0L)

internal fun Routine_run.toDomain(stepRows: List<Routine_run_step>): RoutineRun {
    val (live, removed) = stepRows.partition { it.deleted_at == null }
    return RoutineRun(
        id = id,
        routineId = routine_id,
        title = title,
        variant = Variant.fromStorage(variant),
        source = if (source == RunSource.SPONTANEOUS.name) RunSource.SPONTANEOUS else RunSource.PLANNED,
        day = LocalDate.parse(day),
        state = RunState.fromStorage(state),
        startedAt = Instant.fromEpochMilliseconds(started_at),
        endedAt = ended_at?.let(Instant::fromEpochMilliseconds),
        pausedAt = paused_at?.let(Instant::fromEpochMilliseconds),
        pause = pause_ms.milliseconds,
        notes = notes,
        steps = live.map { it.toDomain() },
        templateVersion = template_version,
        removed = removed.map { it.toDomain() },
        declared = RunDeclaration(quantity?.toInt(), result_reached?.let { it != 0L }),
    )
}

internal fun Routine_run_step.toDomain() =
    RunStep(
        id = id,
        stepId = step_id,
        title = title,
        isPhase = is_phase != 0L,
        requirement = Requirement.fromStorage(requirement),
        minutes = minutes?.toInt(),
        state = StepState.fromStorage(state),
        doneAt = done_at?.let(Instant::fromEpochMilliseconds),
    )
