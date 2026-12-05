package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlinx.coroutines.flow.map

/** Edits to the steps of a run in progress: ticking, adding, removing and reordering. */
internal class RunStepEdits(
    private val rows: RunRows,
) {
    private val runSteps = rows.steps

    suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit> =
        rows.writing {
            val row = rows.liveStep(runId, stepId) ?: return@writing
            val now = rows.nowMs()
            runSteps.setState(
                state = state.name,
                doneAt = if (state == StepState.PENDING) null else now,
                updatedAt = now,
                id = row.id,
            )
            rows.recordStep(row.id)
        }

    suspend fun addStep(runId: String, title: String): Outcome<Unit> {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return rows.writing {
            if (!rows.isActive(runId)) return@writing
            val position = runSteps.maxPosition(runId).executeAsOne() + 1
            // Added on the fly: it never blocks completion.
            rows.insertStep(runId, null, clean, false, Requirement.OPTIONAL, null, position)
        }
    }

    suspend fun removeStep(runId: String, stepId: String): Outcome<Unit> =
        rows.writing {
            val row = rows.liveStep(runId, stepId) ?: return@writing
            if (row.state == StepState.DONE.name) return@writing
            val now = rows.nowMs()
            runSteps.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
            rows.recordStep(row.id)
        }

    suspend fun moveStep(runId: String, stepId: String, offset: Int): Outcome<Unit> =
        rows.writing {
            if (rows.liveStep(runId, stepId) == null) return@writing
            val live = rows.liveSteps(runId)
            val index = live.indexOfFirst { it.id == stepId }
            val target = index + offset
            if (target !in live.indices) return@writing
            rows.writeOrder(live.toMutableList().apply { add(target, removeAt(index)) }.map { it.id })
        }
}
