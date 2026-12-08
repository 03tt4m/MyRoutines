package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val NOON = LocalTime(12, 0)

private val CORRECTABLE = setOf(RunState.COMPLETED, RunState.PARTIAL, RunState.SKIPPED)

/** Changes to what already happened: adding, correcting and deleting closed runs. */
internal class RunHistoryEdits(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ledger: ActivityLedger,
    private val rows: RunRows,
    private val ids: IdGenerator,
    private val zones: ZoneProvider,
    private val clock: Clock,
) {
    private val runs = rows.runs
    private val runSteps = rows.steps

    suspend fun recordDone(routineId: String, day: LocalDate): Outcome<String> =
        rows.writingOutcome {
            val today = clock.today(zones.current())
            val routine = rows.loadRoutine(routineId)
            val running = day == today && runs.selectActive().executeAsList().any { it.routine_id == routineId }
            when {
                routine == null -> {
                    Outcome.Failure(AppError.NotFound("routine", routineId))
                }

                day > today -> {
                    Outcome.Failure(AppError.Validation("day", "In the future", AppError.Validation.Reason.INVALID))
                }

                running -> {
                    Outcome.Failure(AppError.Conflict("Routine in progress"))
                }

                else -> {
                    Outcome.Success(insertDone(routine, day, today))
                }
            }
        }

    private fun insertDone(routine: Routine, day: LocalDate, today: LocalDate): String {
        val usual = routine.minutesFor(routine.defaultVariant)?.minutes ?: Duration.ZERO
        // A day gone by gets the planned time at the usual hour; today it is just ticked now.
        val start =
            if (day == today) clock.now() else day.atTime(routine.preferredTime ?: NOON).toInstant(zones.current())
        val end = if (day == today) start else start + usual
        val id = ids.newId()
        val now = rows.nowMs()
        runs.insert(
            id = id,
            routine_id = routine.id,
            title = routine.title,
            variant = routine.defaultVariant.name,
            source = (if (routine.isPlannedOn(day)) RunSource.PLANNED else RunSource.SPONTANEOUS).name,
            day = day.toString(),
            state = RunState.COMPLETED.name,
            started_at = start.toEpochMilliseconds(),
            ended_at = end.toEpochMilliseconds(),
            device_id = outbox.deviceId(),
            created_at = now,
            updated_at = now,
            template_version = routine.version,
        )
        routine.stepsFor(routine.defaultVariant).forEachIndexed { index, step ->
            val stepId =
                rows.insertStep(id, step.id, step.title, step.isPhase, step.requirement, step.minutes, index.toLong())
            if (!step.isPhase) setStepRow(stepId, StepState.DONE, end.toEpochMilliseconds())
        }
        runs.setEnded(
            state = RunState.COMPLETED.name,
            endedAt = end.toEpochMilliseconds(),
            pauseMs = 0,
            activityId = ledger.insert(entry(routine, start, end)),
            notes = "",
            quantity = null,
            resultReached = null,
            updatedAt = now,
            id = id,
        )
        rows.recordRun(id)
        return id
    }

    private fun entry(routine: Routine, start: Instant, end: Instant) =
        LedgerEntry(
            source = "ROUTINE",
            title = routine.title,
            startedAt = start,
            endedAt = end,
            duration = end - start,
            pause = Duration.ZERO,
            outcome = RunState.COMPLETED.name,
            notes = "",
            routineId = routine.id,
        )

    suspend fun undoToday(routineId: String): Outcome<Unit> =
        rows.writing {
            val day = clock.today(zones.current()).toString()
            runs
                .selectSince(day)
                .executeAsList()
                .filter { it.routine_id == routineId && it.day == day && it.state == RunState.COMPLETED.name }
                .forEach(::remove)
        }

    suspend fun correctStep(runId: String, stepId: String, done: Boolean): Outcome<Unit> =
        rows.writing {
            val row = closedRow(runId) ?: return@writing
            val step = runSteps.selectById(stepId).executeAsOneOrNull()?.takeIf { it.run_id == runId } ?: return@writing
            setStepRow(step.id, if (done) StepState.DONE else StepState.SKIPPED, row.ended_at)
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            setOutcome(row, if (run.missingMandatory == 0) RunState.COMPLETED else RunState.PARTIAL)
        }

    suspend fun correctOutcome(runId: String, state: RunState): Outcome<Unit> =
        rows.writing {
            val row = closedRow(runId) ?: return@writing
            if (state in CORRECTABLE) setOutcome(row, state)
        }

    suspend fun delete(runId: String): Outcome<Unit> =
        rows.writing {
            closedRow(runId)?.let(::remove)
        }

    private fun closedRow(runId: String): Routine_run? =
        runs
            .selectById(runId)
            .executeAsOneOrNull()
            ?.takeIf { it.deleted_at == null && !RunState.fromStorage(it.state).isActive }

    private fun setStepRow(stepId: String, state: StepState, at: Long?) {
        runSteps.setState(state = state.name, doneAt = at, updatedAt = rows.nowMs(), id = stepId)
        rows.recordStep(stepId)
    }

    private fun setOutcome(row: Routine_run, state: RunState) {
        runs.setOutcome(state = state.name, updatedAt = rows.nowMs(), id = row.id)
        rows.recordRun(row.id)
        val activityId = row.activity_id ?: return
        val activity = database.activityEntryQueries.selectById(activityId).executeAsOneOrNull() ?: return
        ledger.refresh(
            activityId,
            Instant.fromEpochMilliseconds(activity.ended_at),
            activity.duration_ms.milliseconds,
            activity.pause_ms.milliseconds,
            state.name,
        )
    }

    private fun remove(row: Routine_run) {
        val now = rows.nowMs()
        runs.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
        rows.recordRun(row.id)
        val activityId = row.activity_id ?: return
        if (database.activityEntryQueries.selectById(activityId).executeAsOneOrNull() == null) return
        database.activityEntryQueries.setDeleted(deletedAt = now, updatedAt = now, id = activityId)
        ledger.record(activityId)
    }
}
