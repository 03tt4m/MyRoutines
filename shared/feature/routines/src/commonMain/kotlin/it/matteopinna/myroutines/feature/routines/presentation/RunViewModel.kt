package it.matteopinna.myroutines.feature.routines.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

private const val STOP_TIMEOUT_MS = 5_000L

/** Execution of one run (spec §4 Execution). Every tap is saved at once. */
class RunViewModel(
    private val runId: String,
    private val runs: RunRepository,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val run: StateFlow<RoutineRun?> =
        runs.observe(runId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun now(): Instant = clock.now()

    fun setStep(step: RunStep, state: StepState) = perform { runs.setStep(runId, step.id, state) }

    /** Checklist mode: a tap toggles between done and to do. */
    fun toggle(step: RunStep) = setStep(step, if (step.state == StepState.DONE) StepState.PENDING else StepState.DONE)

    fun addStep(title: String) = perform { runs.addStep(runId, title) }

    fun pause() = perform { runs.pause(runId) }

    fun resume() = perform { runs.resume(runId) }

    fun finish(notes: String, onDone: (RunState) -> Unit) =
        viewModelScope.launch {
            when (val outcome = runs.finish(runId, notes)) {
                is Outcome.Success -> onDone(outcome.value)
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }

    fun abandon(onDone: () -> Unit) =
        viewModelScope.launch {
            val outcome = runs.abandon(runId)
            if (outcome is Outcome.Success) onDone() else queue.reportFailure(outcome)
        }

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }
}
