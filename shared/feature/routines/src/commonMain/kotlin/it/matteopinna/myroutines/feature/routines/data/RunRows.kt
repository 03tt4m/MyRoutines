package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.Routine_run_step
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The rows of runs and of their steps, with the lookups and writes the run collaborators share. */
internal class RunRows(
    private val database: MyRoutinesDatabase,
    private val payloads: RoutinePayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val conditions: StepConditions,
) {
    val runs = database.routineRunQueries
    val steps = database.routineRunStepQueries

    fun now(): Instant = clock.now()

    fun nowMs(): Long = clock.now().toEpochMilliseconds()

    fun recordRun(id: String) = payloads.record(runs.selectById(id).executeAsOne())

    fun recordStep(id: String) = payloads.record(steps.selectById(id).executeAsOne())

    fun loadRoutine(id: String): Routine? =
        database.routineQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.takeIf { it.deleted_at == null }
            ?.toDomain(database.routineStepQueries.selectForRoutine(id).executeAsList())

    fun activeRow(runId: String): Routine_run? =
        runs.selectById(runId).executeAsOneOrNull()?.takeIf { RunState.fromStorage(it.state).isActive }

    /** Whether [routineId] is really in progress; a run with nothing marked is thrown away. */
    fun inProgress(routineId: String): Boolean {
        val active = runs.selectActive().executeAsList().filter { it.routine_id == routineId }
        val (started, empty) = active.partition { it.toDomain(steps.selectForRun(it.id).executeAsList()).isStarted }
        empty.forEach {
            val now = nowMs()
            runs.setDeleted(deletedAt = now, updatedAt = now, id = it.id)
            recordRun(it.id)
        }
        return started.isNotEmpty()
    }

    fun liveSteps(runId: String): List<Routine_run_step> =
        steps.selectForRun(runId).executeAsList().filter { it.deleted_at == null }

    /** The step, when it is still in a run in progress. */
    fun liveStep(runId: String, stepId: String): Routine_run_step? =
        steps
            .selectById(stepId)
            .executeAsOneOrNull()
            ?.takeIf { it.run_id == runId && it.deleted_at == null && activeRow(runId) != null }

    fun isActive(runId: String): Boolean = activeRow(runId) != null

    /** Copies a template step into a run; a conditional step not needed now comes in already skipped. */
    fun insertFromTemplate(runId: String, step: RoutineStep, position: Long): String {
        val needed = conditions.isNeeded(step)
        val id = insertStep(runId, step.id, step.title, step.isPhase, step.requirement, step.minutes, position)
        if (!needed) {
            steps.setState(state = StepState.SKIPPED.name, doneAt = null, updatedAt = nowMs(), id = id)
            recordStep(id)
        }
        return id
    }

    /** Returns the id of the new run step. */
    fun insertStep(
        runId: String,
        stepId: String?,
        title: String,
        isPhase: Boolean,
        requirement: Requirement,
        minutes: Int?,
        position: Long,
    ): String {
        val id = ids.newId()
        steps.insert(
            id = id,
            run_id = runId,
            step_id = stepId,
            title = title,
            is_phase = if (isPhase) 1L else 0L,
            requirement = requirement.name,
            minutes = minutes?.toLong(),
            position = position,
            updated_at = nowMs(),
        )
        recordStep(id)
        return id
    }

    /** Renumbers [order] from zero, writing only the steps whose position changed. */
    fun writeOrder(order: List<String>) {
        val now = nowMs()
        order.forEachIndexed { index, id ->
            val row = steps.selectById(id).executeAsOne()
            if (row.position == index.toLong()) return@forEachIndexed
            steps.setPosition(position = index.toLong(), updatedAt = now, id = id)
            recordStep(id)
        }
    }

    fun markVersion(runId: String, version: Long) {
        val row = runs.selectById(runId).executeAsOne()
        if (row.template_version == version) return
        runs.setTemplateVersion(templateVersion = version, updatedAt = nowMs(), id = runId)
        recordRun(runId)
    }

    suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)

    suspend fun <T> writingOutcome(block: () -> Outcome<T>): Outcome<T> =
        when (val outcome = writing(block)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> outcome
        }
}
