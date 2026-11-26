package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.Routine_run_step
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.domain.daysFromBits
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Below this, an abandoned run is not worth an entry in the Activity Ledger. */
private val MIN_LOGGED = 1.minutes

internal class SqlRunRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val payloads: RoutinePayloads,
    private val ledger: ActivityLedger,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : RunRepository {
    private val runs = database.routineRunQueries
    private val runSteps = database.routineRunStepQueries

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeActive(): Flow<List<RoutineRun>> =
        runs.selectActive().asFlow().mapToList(dispatchers.io).flatMapLatest { rows ->
            if (rows.isEmpty()) {
                flowOf(emptyList())
            } else {
                runSteps.selectForRuns(rows.map { it.id }).asFlow().mapToList(dispatchers.io).map { stepRows ->
                    val byRun = stepRows.groupBy { it.run_id }
                    rows.map { it.toDomain(byRun[it.id].orEmpty()) }
                }
            }
        }

    override fun observe(id: String): Flow<RoutineRun?> =
        combine(
            runs.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            runSteps.selectForRun(id).asFlow().mapToList(dispatchers.io),
        ) { row, stepRows -> row?.takeIf { it.deleted_at == null }?.toDomain(stepRows) }

    override fun observeSince(since: LocalDate): Flow<List<RoutineRun>> =
        runs.selectSince(since.toString()).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { it.toDomain(emptyList()) }
        }

    override suspend fun start(routineId: String, variant: Variant): Outcome<String> =
        writingOutcome {
            val routine =
                database.routineQueries
                    .selectById(routineId)
                    .executeAsOneOrNull()
                    ?.takeIf { it.deleted_at == null }
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", routineId))
            if (runs.selectActive().executeAsList().any { it.routine_id == routineId }) {
                return@writingOutcome Outcome.Failure(AppError.Conflict("Routine already in progress"))
            }
            val now = clock.now()
            val day = clock.today()
            val planned = day.dayOfWeek in daysFromBits(routine.days.toInt())
            val id = ids.newId()
            runs.insert(
                id = id,
                routine_id = routineId,
                title = routine.title,
                variant = variant.name,
                source = (if (planned) RunSource.PLANNED else RunSource.SPONTANEOUS).name,
                day = day.toString(),
                state = RunState.RUNNING.name,
                started_at = now.toEpochMilliseconds(),
                ended_at = null,
                device_id = outbox.deviceId(),
                created_at = now.toEpochMilliseconds(),
                updated_at = now.toEpochMilliseconds(),
            )
            payloads.record(runs.selectById(id).executeAsOne())
            val template = database.routineStepQueries.selectForRoutine(routineId).executeAsList()
            Routine(id = routineId, title = routine.title, steps = template.map { it.toDomain() })
                .stepsFor(variant)
                .forEachIndexed { index, step ->
                    insertStep(id, step.id, step.title, step.isPhase, step.requirement, step.minutes, index.toLong())
                }
            Outcome.Success(id)
        }

    override suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit> =
        database.write(dispatchers) {
            val row = runSteps.selectById(stepId).executeAsOneOrNull() ?: return@write
            if (row.run_id != runId || !isActive(runId)) return@write
            val now = clock.now().toEpochMilliseconds()
            runSteps.setState(
                state = state.name,
                doneAt = if (state == StepState.PENDING) null else now,
                updatedAt = now,
                id = stepId,
            )
            payloads.record(runSteps.selectById(stepId).executeAsOne())
        }

    override suspend fun addStep(runId: String, title: String): Outcome<Unit> {
        val clean = title.trim()
        if (clean.isEmpty()) return Outcome.Failure(AppError.Validation("title", "Title is empty"))
        return database.write(dispatchers) {
            if (!isActive(runId)) return@write
            val position = runSteps.maxPosition(runId).executeAsOne() + 1
            // Added on the fly: it never blocks completion.
            insertStep(runId, null, clean, false, Requirement.OPTIONAL, null, position)
        }
    }

    override suspend fun pause(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = runs.selectById(runId).executeAsOneOrNull() ?: return@write
            if (row.state != RunState.RUNNING.name) return@write
            val now = clock.now().toEpochMilliseconds()
            runs.setPaused(pausedAt = now, updatedAt = now, id = runId)
            payloads.record(runs.selectById(runId).executeAsOne())
        }

    override suspend fun resume(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = runs.selectById(runId).executeAsOneOrNull() ?: return@write
            if (row.state != RunState.PAUSED.name) return@write
            val now = clock.now().toEpochMilliseconds()
            runs.setResumed(pauseMs = row.pauseUntil(now), updatedAt = now, id = runId)
            payloads.record(runs.selectById(runId).executeAsOne())
        }

    override suspend fun finish(runId: String, notes: String): Outcome<RunState> =
        writingOutcome {
            val row = runs.selectById(runId).executeAsOneOrNull()
            if (row == null || !RunState.fromStorage(row.state).isActive) {
                return@writingOutcome Outcome.Failure(AppError.NotFound("routine_run", runId))
            }
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            val state = run.endState()
            end(row, run, state, notes)
            Outcome.Success(state)
        }

    override suspend fun abandon(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = runs.selectById(runId).executeAsOneOrNull() ?: return@write
            if (!RunState.fromStorage(row.state).isActive) return@write
            end(row, row.toDomain(runSteps.selectForRun(runId).executeAsList()), RunState.ABANDONED, row.notes)
        }

    override suspend fun skipToday(routineId: String): Outcome<Unit> =
        writingOutcome {
            val day = clock.today().toString()
            val today = runs.selectSince(day).executeAsList().filter { it.routine_id == routineId && it.day == day }
            if (today.any { RunState.fromStorage(it.state).isActive }) {
                return@writingOutcome Outcome.Failure(AppError.Conflict("Routine in progress"))
            }
            if (today.isNotEmpty()) return@writingOutcome Outcome.Success(Unit)
            val routine =
                database.routineQueries.selectById(routineId).executeAsOneOrNull()
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", routineId))
            val now = clock.now().toEpochMilliseconds()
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
            )
            payloads.record(runs.selectById(id).executeAsOne())
            Outcome.Success(Unit)
        }

    /** Closes the run; time actually spent goes to the Activity Ledger (spec §4 Spontaneous routine). */
    private fun end(row: Routine_run, run: RoutineRun, state: RunState, notes: String) {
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
            updatedAt = now.toEpochMilliseconds(),
            id = row.id,
        )
        payloads.record(runs.selectById(row.id).executeAsOne())
    }

    private fun insertStep(
        runId: String,
        stepId: String?,
        title: String,
        isPhase: Boolean,
        requirement: Requirement,
        minutes: Int?,
        position: Long,
    ) {
        val id = ids.newId()
        runSteps.insert(
            id = id,
            run_id = runId,
            step_id = stepId,
            title = title,
            is_phase = if (isPhase) 1L else 0L,
            requirement = requirement.name,
            minutes = minutes?.toLong(),
            position = position,
            updated_at = clock.now().toEpochMilliseconds(),
        )
        payloads.record(runSteps.selectById(id).executeAsOne())
    }

    private fun isActive(runId: String): Boolean =
        runs.selectById(runId).executeAsOneOrNull()?.let { RunState.fromStorage(it.state).isActive } == true

    private suspend fun <T> writingOutcome(block: () -> Outcome<T>): Outcome<T> =
        when (val outcome = database.write(dispatchers, block)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> outcome
        }
}

/** Pause so far, including the one in progress. */
private fun Routine_run.pauseUntil(now: Long): Long = pause_ms + (paused_at?.let { now - it } ?: 0L)

private fun Routine_run.toDomain(stepRows: List<Routine_run_step>) =
    RoutineRun(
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
        steps = stepRows.map { it.toDomain() },
    )

private fun Routine_run_step.toDomain() =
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
