package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.routines.domain.StepState

/** Edits to the steps of a run in progress: ticking and skipping. */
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
}
