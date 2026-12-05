package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunReshaper
import it.matteopinna.myroutines.feature.routines.domain.RunSlot
import it.matteopinna.myroutines.feature.routines.domain.TemplateFromRun
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.minutes

/** How a run in progress and its template exchange changes. */
internal class RunTemplateSync(
    private val rows: RunRows,
    private val templates: SqlRoutineRepository,
    private val ids: IdGenerator,
) {
    private val runs = rows.runs
    private val runSteps = rows.steps

    suspend fun changeVariant(runId: String, variant: Variant): Outcome<Unit> =
        rows.writing {
            val row = rows.activeRow(runId) ?: return@writing
            if (row.variant == variant.name) return@writing
            val routine = rows.loadRoutine(row.routine_id) ?: return@writing
            reshape(runId, routine.stepsFor(variant), refresh = false)
            val now = rows.nowMs()
            runs.setVariant(variant = variant.name, templateVersion = routine.version, updatedAt = now, id = runId)
            rows.recordRun(runId)
        }

    suspend fun applyTemplate(runId: String): Outcome<Unit> =
        rows.writing {
            val row = rows.activeRow(runId) ?: return@writing
            val routine = rows.loadRoutine(row.routine_id) ?: return@writing
            reshape(runId, routine.stepsFor(Variant.fromStorage(row.variant)), refresh = true)
            rows.markVersion(runId, routine.version)
        }

    suspend fun keepVersion(runId: String): Outcome<Unit> =
        rows.writing {
            val row = rows.activeRow(runId) ?: return@writing
            val routine = rows.loadRoutine(row.routine_id) ?: return@writing
            rows.markVersion(runId, routine.version)
        }

    suspend fun saveToTemplate(runId: String): Outcome<Unit> =
        rows.writingOutcome {
            val row =
                rows.activeRow(runId) ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine_run", runId))
            val routine =
                rows.loadRoutine(row.routine_id)
                    ?: return@writingOutcome Outcome.Failure(AppError.NotFound("routine", row.routine_id))
            val run = row.toDomain(runSteps.selectForRun(runId).executeAsList())
            val (steps, links) = TemplateFromRun.merge(routine.steps, run, ids::newId)
            val updated = routine.copy(steps = steps)
            updated.validate()?.let { return@writingOutcome Outcome.Failure(it) }
            templates.saveInTransaction(updated)
            // The run's new steps now come from the template, so a later update does not add them twice.
            val now = rows.nowMs()
            links.forEach { (runStepId, templateStepId) ->
                runSteps.setStepId(stepId = templateStepId, updatedAt = now, id = runStepId)
                rows.recordStep(runStepId)
            }
            rows.markVersion(runId, rows.loadRoutine(row.routine_id)?.version ?: routine.version)
            Outcome.Success(Unit)
        }

    /** Applies [RunReshaper] to the run: removes, refreshes, adds and renumbers in one go. */
    private fun reshape(runId: String, target: List<RoutineStep>, refresh: Boolean) {
        val live = rows.liveSteps(runId)
        val plan = RunReshaper.reshape(live.map { it.toDomain() }, target, refresh)
        if (plan.isNoOp(live.map { it.toDomain() })) return
        val now = rows.nowMs()
        plan.removed.forEach { step ->
            runSteps.setDeleted(deletedAt = now, updatedAt = now, id = step.id)
            rows.recordStep(step.id)
        }
        val order =
            plan.slots.mapIndexed { index, slot ->
                when (slot) {
                    is RunSlot.Kept -> keep(slot, now)
                    is RunSlot.Added -> add(runId, slot.step, index)
                }
            }
        rows.writeOrder(order)
    }

    private fun keep(slot: RunSlot.Kept, now: Long): String {
        slot.refresh?.let { template ->
            runSteps.setContent(
                title = template.title,
                requirement = template.requirement.name,
                minutes = template.minutes?.toLong(),
                updatedAt = now,
                id = slot.step.id,
            )
            rows.recordStep(slot.step.id)
        }
        return slot.step.id
    }

    private fun add(runId: String, step: RoutineStep, index: Int): String =
        rows.insertStep(runId, step.id, step.title, step.isPhase, step.requirement, step.minutes, index.toLong())
}
