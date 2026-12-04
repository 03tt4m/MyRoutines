package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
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
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunReshaper
import it.matteopinna.myroutines.feature.routines.domain.RunSlot
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.TemplateFromRun
import it.matteopinna.myroutines.feature.routines.domain.Variant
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
    private val templates: SqlRoutineRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : RunRepository {
    private val runs = database.routineRunQueries
    private val runSteps = database.routineRunStepQueries

    override fun observeActive(): Flow<List<RoutineRun>> =
        withSteps(
            runs.selectActive().asFlow().mapToList(dispatchers.io),
        )

    override fun observe(id: String): Flow<RoutineRun?> =
        combine(
            runs.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            runSteps.selectForRun(id).asFlow().mapToList(dispatchers.io),
        ) { row, stepRows -> row?.takeIf { it.deleted_at == null }?.toDomain(stepRows) }

    override fun observeSince(since: LocalDate): Flow<List<RoutineRun>> =
        runs.selectSince(since.toString()).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { it.toDomain(emptyList()) }
        }

    override fun observeHistory(routineId: String, limit: Long): Flow<List<RoutineRun>> =
        withSteps(runs.selectForRoutine(routineId, limit).asFlow().mapToList(dispatchers.io))

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun withSteps(rowsFlow: Flow<List<Routine_run>>): Flow<List<RoutineRun>> =
        rowsFlow.flatMapLatest { rows ->
            if (rows.isEmpty()) {
                flowOf(emptyList())
            } else {
                runSteps.selectForRuns(rows.map { it.id }).asFlow().mapToList(dispatchers.io).map { stepRows ->
                    val byRun = stepRows.groupBy { it.run_id }
                    rows.map { it.toDomain(byRun[it.id].orEmpty()) }
                }
            }
        }

    override suspend fun start(routineId: String, variant: Variant): Outcome<String> =
        writingOutcome {
            val routine =
                loadRoutine(routineId)
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", routineId))
            if (runs.selectActive().executeAsList().any { it.routine_id == routineId }) {
                return@writingOutcome Outcome.Failure(AppError.Conflict("Routine already in progress"))
            }
            val now = clock.now()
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
            payloads.record(runs.selectById(id).executeAsOne())
            routine.stepsFor(variant).forEachIndexed { index, step ->
                insertStep(id, step.id, step.title, step.isPhase, step.requirement, step.minutes, index.toLong())
            }
            Outcome.Success(id)
        }

    override suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit> =
        database.write(dispatchers) {
            val row = liveStep(runId, stepId) ?: return@write
            val now = clock.now().toEpochMilliseconds()
            runSteps.setState(
                state = state.name,
                doneAt = if (state == StepState.PENDING) null else now,
                updatedAt = now,
                id = row.id,
            )
            payloads.record(runSteps.selectById(row.id).executeAsOne())
        }

    override suspend fun addStep(runId: String, title: String): Outcome<Unit> {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return database.write(dispatchers) {
            if (!isActive(runId)) return@write
            val position = runSteps.maxPosition(runId).executeAsOne() + 1
            // Added on the fly: it never blocks completion.
            insertStep(runId, null, clean, false, Requirement.OPTIONAL, null, position)
        }
    }

    override suspend fun removeStep(runId: String, stepId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = liveStep(runId, stepId) ?: return@write
            if (row.state == StepState.DONE.name) return@write
            val now = clock.now().toEpochMilliseconds()
            runSteps.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
            payloads.record(runSteps.selectById(row.id).executeAsOne())
        }

    override suspend fun moveStep(runId: String, stepId: String, offset: Int): Outcome<Unit> =
        database.write(dispatchers) {
            if (liveStep(runId, stepId) == null) return@write
            val live = liveSteps(runId)
            val index = live.indexOfFirst { it.id == stepId }
            val target = index + offset
            if (target !in live.indices) return@write
            writeOrder(live.toMutableList().apply { add(target, removeAt(index)) }.map { it.id })
        }

    override suspend fun changeVariant(runId: String, variant: Variant): Outcome<Unit> =
        database.write(dispatchers) {
            val row = activeRow(runId) ?: return@write
            if (row.variant == variant.name) return@write
            val routine = loadRoutine(row.routine_id) ?: return@write
            reshape(runId, routine.stepsFor(variant), refresh = false)
            val now = clock.now().toEpochMilliseconds()
            runs.setVariant(variant = variant.name, templateVersion = routine.version, updatedAt = now, id = runId)
            payloads.record(runs.selectById(runId).executeAsOne())
        }

    override suspend fun applyTemplate(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = activeRow(runId) ?: return@write
            val routine = loadRoutine(row.routine_id) ?: return@write
            reshape(runId, routine.stepsFor(Variant.fromStorage(row.variant)), refresh = true)
            markVersion(runId, routine.version)
        }

    override suspend fun keepVersion(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = activeRow(runId) ?: return@write
            val routine = loadRoutine(row.routine_id) ?: return@write
            markVersion(runId, routine.version)
        }

    override suspend fun saveToTemplate(runId: String): Outcome<Unit> =
        writingOutcome {
            val row =
                activeRow(runId) ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine_run", runId))
            val routine =
                loadRoutine(row.routine_id)
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", row.routine_id))
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            val (steps, links) = TemplateFromRun.merge(routine.steps, run, ids::newId)
            val updated = routine.copy(steps = steps)
            updated.validate()?.let { return@writingOutcome Outcome.Failure(it) }
            templates.saveInTransaction(updated)
            // The run's new steps now come from the template, so a later update does not add them twice.
            val now = clock.now().toEpochMilliseconds()
            links.forEach { (runStepId, templateStepId) ->
                runSteps.setStepId(stepId = templateStepId, updatedAt = now, id = runStepId)
                payloads.record(runSteps.selectById(runStepId).executeAsOne())
            }
            markVersion(runId, loadRoutine(row.routine_id)?.version ?: routine.version)
            Outcome.Success(Unit)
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
            val row =
                activeRow(runId) ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine_run", runId))
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            val state = run.verdict(loadRoutine(row.routine_id), clock.now()).state
            end(row, run, state, notes)
            Outcome.Success(state)
        }

    override suspend fun abandon(runId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = activeRow(runId) ?: return@write
            end(row, row.toDomain(runSteps.selectForRun(runId).executeAsList()), RunState.ABANDONED, row.notes)
        }

    override suspend fun skipToday(routineId: String): Outcome<Unit> =
        writingOutcome {
            val day = clock.today(zones.current()).toString()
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
                template_version = routine.version,
            )
            payloads.record(runs.selectById(id).executeAsOne())
            Outcome.Success(Unit)
        }

    /** Applies [RunReshaper] to the run: removes, refreshes, adds and renumbers in one go. */
    private fun reshape(runId: String, target: List<RoutineStep>, refresh: Boolean) {
        val live = liveSteps(runId)
        val plan = RunReshaper.reshape(live.map { it.toDomain() }, target, refresh)
        if (plan.isNoOp(live.map { it.toDomain() })) return
        val now = clock.now().toEpochMilliseconds()
        plan.removed.forEach { step ->
            runSteps.setDeleted(deletedAt = now, updatedAt = now, id = step.id)
            payloads.record(runSteps.selectById(step.id).executeAsOne())
        }
        val order =
            plan.slots.mapIndexed { index, slot ->
                when (slot) {
                    is RunSlot.Kept -> {
                        slot.refresh?.let { template ->
                            runSteps.setContent(
                                title = template.title,
                                requirement = template.requirement.name,
                                minutes = template.minutes?.toLong(),
                                updatedAt = now,
                                id = slot.step.id,
                            )
                            payloads.record(runSteps.selectById(slot.step.id).executeAsOne())
                        }
                        slot.step.id
                    }

                    is RunSlot.Added -> {
                        val step = slot.step
                        insertStep(
                            runId,
                            step.id,
                            step.title,
                            step.isPhase,
                            step.requirement,
                            step.minutes,
                            index.toLong(),
                        )
                    }
                }
            }
        writeOrder(order)
    }

    /** Renumbers [order] from zero, writing only the steps whose position changed. */
    private fun writeOrder(order: List<String>) {
        val now = clock.now().toEpochMilliseconds()
        order.forEachIndexed { index, id ->
            val row = runSteps.selectById(id).executeAsOne()
            if (row.position == index.toLong()) return@forEachIndexed
            runSteps.setPosition(position = index.toLong(), updatedAt = now, id = id)
            payloads.record(runSteps.selectById(id).executeAsOne())
        }
    }

    private fun markVersion(runId: String, version: Long) {
        val row = runs.selectById(runId).executeAsOne()
        if (row.template_version == version) return
        runs.setTemplateVersion(templateVersion = version, updatedAt = clock.now().toEpochMilliseconds(), id = runId)
        payloads.record(runs.selectById(runId).executeAsOne())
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

    /** Returns the id of the new run step. */
    private fun insertStep(
        runId: String,
        stepId: String?,
        title: String,
        isPhase: Boolean,
        requirement: Requirement,
        minutes: Int?,
        position: Long,
    ): String {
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
        return id
    }

    private fun loadRoutine(id: String): Routine? =
        database.routineQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.takeIf { it.deleted_at == null }
            ?.toDomain(database.routineStepQueries.selectForRoutine(id).executeAsList())

    private fun activeRow(runId: String): Routine_run? =
        runs.selectById(runId).executeAsOneOrNull()?.takeIf { RunState.fromStorage(it.state).isActive }

    private fun liveSteps(runId: String): List<Routine_run_step> =
        runSteps.selectForRun(runId).executeAsList().filter { it.deleted_at == null }

    /** The step, when it is still in a run in progress. */
    private fun liveStep(runId: String, stepId: String): Routine_run_step? =
        runSteps
            .selectById(stepId)
            .executeAsOneOrNull()
            ?.takeIf { it.run_id == runId && it.deleted_at == null && activeRow(runId) != null }

    private fun isActive(runId: String): Boolean = activeRow(runId) != null

    private suspend fun <T> writingOutcome(block: () -> Outcome<T>): Outcome<T> =
        when (val outcome = database.write(dispatchers, block)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> outcome
        }
}

/** Pause so far, including the one in progress. */
private fun Routine_run.pauseUntil(now: Long): Long = pause_ms + (paused_at?.let { now - it } ?: 0L)

private fun Routine_run.toDomain(stepRows: List<Routine_run_step>): RoutineRun {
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
    )
}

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
