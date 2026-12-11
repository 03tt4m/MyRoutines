package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

internal class SqlRunRepository(
    database: MyRoutinesDatabase,
    outbox: SyncOutbox,
    payloads: RoutinePayloads,
    ledger: ActivityLedger,
    templates: SqlRoutineRepository,
    ids: IdGenerator,
    clock: Clock,
    zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    signals: RuleContextProvider = EmptyRuleContextProvider,
) : RunRepository {
    private val rows =
        RunRows(database, payloads, ids, clock, dispatchers, StepConditions(database, signals, clock, zones))
    private val lifecycle = RunLifecycle(database, outbox, ledger, rows, ids, zones, clock)
    private val stepEdits = RunStepEdits(rows)
    private val templateSync = RunTemplateSync(rows)
    private val history = RunHistoryEdits(database, outbox, ledger, rows, ids, zones, clock)
    private val runs = rows.runs
    private val runSteps = rows.steps

    override fun observeActive(): Flow<List<RoutineRun>> = activeRuns().map { all -> all.filter { it.isStarted } }

    private fun activeRuns(): Flow<List<RoutineRun>> = withSteps(runs.selectActive().asFlow().mapToList(dispatchers.io))

    override fun observe(id: String): Flow<RoutineRun?> =
        combine(
            runs.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            runSteps.selectForRun(id).asFlow().mapToList(dispatchers.io),
        ) { row, stepRows -> row?.takeIf { it.deleted_at == null }?.toDomain(stepRows) }

    override fun observeSince(since: LocalDate): Flow<List<RoutineRun>> =
        combine(runs.selectSince(since.toString()).asFlow().mapToList(dispatchers.io), activeRuns()) { rows, active ->
            val unstarted = active.filterNot { it.isStarted }.mapTo(mutableSetOf()) { it.id }
            rows.filterNot { it.id in unstarted }.map { it.toDomain(emptyList()) }
        }

    override fun observeHistory(routineId: String, limit: Long): Flow<List<RoutineRun>> =
        withSteps(runs.selectForRoutine(routineId, limit).asFlow().mapToList(dispatchers.io))
            .map { all -> all.filterNot { it.state.isActive && !it.isStarted } }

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
        lifecycle.start(routineId, variant)

    override suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit> =
        stepEdits.setStep(runId, stepId, state)

    override suspend fun changeVariant(runId: String, variant: Variant): Outcome<Unit> =
        templateSync.changeVariant(runId, variant)

    override suspend fun applyTemplate(runId: String): Outcome<Unit> =
        templateSync.applyTemplate(runId)

    override suspend fun keepVersion(runId: String): Outcome<Unit> =
        templateSync.keepVersion(runId)

    override suspend fun pause(runId: String): Outcome<Unit> =
        lifecycle.pause(runId)

    override suspend fun resume(runId: String): Outcome<Unit> =
        lifecycle.resume(runId)

    override suspend fun finish(
        runId: String,
        notes: String,
        declaration: RunDeclaration,
    ): Outcome<RunState> = lifecycle.finish(runId, notes, declaration)

    override suspend fun abandon(runId: String): Outcome<Unit> =
        lifecycle.abandon(runId)

    override suspend fun skipToday(routineId: String): Outcome<Unit> =
        lifecycle.skipToday(routineId)

    override suspend fun recordDone(routineId: String, day: LocalDate): Outcome<String> =
        history.recordDone(routineId, day)

    override suspend fun undoToday(routineId: String): Outcome<Unit> = history.undoToday(routineId)

    override suspend fun correctStep(runId: String, stepId: String, done: Boolean): Outcome<Unit> =
        history.correctStep(runId, stepId, done)

    override suspend fun correctOutcome(runId: String, state: RunState): Outcome<Unit> =
        history.correctOutcome(runId, state)

    override suspend fun deleteRun(runId: String): Outcome<Unit> = history.delete(runId)
}
