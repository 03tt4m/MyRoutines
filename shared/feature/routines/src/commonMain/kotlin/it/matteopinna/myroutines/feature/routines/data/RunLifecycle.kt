package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** Below this, an abandoned run is not worth an entry in the Activity Ledger. */
private val MIN_LOGGED = 1.minutes

/** Starting, pausing, ending and skipping runs; the time spent goes to the Activity Ledger. */
internal class RunLifecycle(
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

    suspend fun start(routineId: String, variant: Variant): Outcome<String> =
        rows.writingOutcome {
            val routine =
                rows.loadRoutine(routineId)
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", routineId))
            if (runs.selectActive().executeAsList().any { it.routine_id == routineId }) {
                return@writingOutcome Outcome.Failure(AppError.Conflict("Routine already in progress"))
            }
            val now = rows.now()
            val day = clock.today(zones.current())
            val id = ids.newId()
            runs.insert(
                id = id,
                routine_id = routineId,
                title = routine.title,
                variant = variant.name,
                source = (if (routine.isPlannedOn(day)) RunSource.PLANNED else RunSource.SPONTANEOUS).name,
                day = day.toString(),
                state = RunState.RUNNING.name,
                started_at = now.toEpochMilliseconds(),
                ended_at = null,
                device_id = outbox.deviceId(),
                created_at = now.toEpochMilliseconds(),
                updated_at = now.toEpochMilliseconds(),
                template_version = routine.version,
            )
            rows.recordRun(id)
            routine.stepsFor(variant).forEachIndexed { index, step ->
                rows.insertFromTemplate(id, step, index.toLong())
            }
            Outcome.Success(id)
        }

    suspend fun pause(runId: String): Outcome<Unit> =
        rows.writing {
            val row = runs.selectById(runId).executeAsOneOrNull() ?: return@writing
            if (row.state != RunState.RUNNING.name) return@writing
            val now = rows.nowMs()
            runs.setPaused(pausedAt = now, updatedAt = now, id = runId)
            rows.recordRun(runId)
        }

    suspend fun resume(runId: String): Outcome<Unit> =
        rows.writing {
            val row = runs.selectById(runId).executeAsOneOrNull() ?: return@writing
            if (row.state != RunState.PAUSED.name) return@writing
            val now = rows.nowMs()
            runs.setResumed(pauseMs = row.pauseUntil(now), updatedAt = now, id = runId)
            rows.recordRun(runId)
        }

    suspend fun finish(
        runId: String,
        notes: String,
        declaration: RunDeclaration,
    ): Outcome<RunState> =
        rows.writingOutcome {
            val row =
                rows.activeRow(runId) ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine_run", runId))
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            val routine = rows.loadRoutine(row.routine_id)
            val state = run.verdict(routine, clock.now(), declaration).state
            end(row, run.copy(declared = declaration), state, notes, routine?.quantityUnit)
            Outcome.Success(state)
        }

    suspend fun abandon(runId: String): Outcome<Unit> =
        rows.writing {
            val row = rows.activeRow(runId) ?: return@writing
            end(row, row.toDomain(runSteps.selectForRun(runId).executeAsList()), RunState.ABANDONED, row.notes)
        }

    suspend fun skipToday(routineId: String): Outcome<Unit> =
        rows.writingOutcome {
            val day = clock.today(zones.current()).toString()
            val today = runs.selectSince(day).executeAsList().filter { it.routine_id == routineId && it.day == day }
            if (today.any { RunState.fromStorage(it.state).isActive }) {
                return@writingOutcome Outcome.Failure(AppError.Conflict("Routine in progress"))
            }
            if (today.isNotEmpty()) return@writingOutcome Outcome.Success(Unit)
            val routine =
                database.routineQueries.selectById(routineId).executeAsOneOrNull()
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", routineId))
            val now = rows.nowMs()
            val id = ids.newId()
            runs.insert(
                id = id,
                routine_id = routineId,
                title = routine.title,
                variant = routine.default_variant,
                source = RunSource.PLANNED.name,
                day = day,
                state = RunState.SKIPPED.name,
                started_at = now,
                ended_at = now,
                device_id = outbox.deviceId(),
                created_at = now,
                updated_at = now,
                template_version = routine.version,
            )
            rows.recordRun(id)
            Outcome.Success(Unit)
        }

    /** Closes the run; time actually spent goes to the Activity Ledger (spec §4 Spontaneous routine). */
    private fun end(
        row: Routine_run,
        run: RoutineRun,
        state: RunState,
        notes: String,
        unit: String? = null,
    ) {
        val now = clock.now()
        val pauseMs = row.pauseUntil(now.toEpochMilliseconds())
        val spent = run.copy(pause = pauseMs.milliseconds, pausedAt = null).activeTimeAt(now)
        val activityId =
            if (state != RunState.ABANDONED || spent >= MIN_LOGGED) {
                ledger.insert(
                    LedgerEntry(
                        source = "ROUTINE",
                        title = run.title,
                        startedAt = run.startedAt,
                        endedAt = now,
                        duration = spent,
                        pause = pauseMs.milliseconds,
                        outcome = state.name,
                        notes = notes,
                        routineId = run.routineId,
                        details =
                            EntryDetails(
                                quantity = run.declared.quantity?.toDouble(),
                                quantityUnit = unit?.takeIf { it.isNotBlank() && run.declared.quantity != null },
                            ),
                    ),
                )
            } else {
                null
            }
        runs.setEnded(
            state = state.name,
            endedAt = now.toEpochMilliseconds(),
            pauseMs = pauseMs,
            activityId = activityId,
            notes = notes,
            quantity = run.declared.quantity?.toLong(),
            resultReached = run.declared.resultReached?.let { if (it) 1L else 0L },
            updatedAt = now.toEpochMilliseconds(),
            id = row.id,
        )
        rows.recordRun(row.id)
    }
}
