package it.matteopinna.myroutines.feature.routines.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunReshaper
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.run_template_saved
import it.matteopinna.myroutines.feature.routines.resources.run_variant_changed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Instant

private const val STOP_TIMEOUT_MS = 5_000L

data class RunUiState(
    val run: RoutineRun,
    /** The template now; null when the routine was deleted. */
    val routine: Routine?,
) {
    /**
     * The template changed since the run took its steps, and updating would change the steps still
     * to do (spec §4 Reference/copy: prompt on template change).
     */
    val templateChanged: Boolean
        get() {
            val template = routine ?: return false
            val version = run.templateVersion ?: return false
            if (!run.state.isActive || template.version == version) return false
            return !RunReshaper.reshape(run.steps, template.stepsFor(run.variant), refresh = true).isNoOp(run.steps)
        }
}

/** Execution of one run (spec §4 Execution). Every tap is saved at once. */
class RunViewModel(
    private val runId: String,
    private val runs: RunRepository,
    routines: RoutineRepository,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<RunUiState?> =
        runs
            .observe(runId)
            .flatMapLatest { run ->
                if (run == null) flowOf(null) else routines.observe(run.routineId).map { RunUiState(run, it) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun now(): Instant = clock.now()

    fun setStep(step: RunStep, state: StepState) = perform { runs.setStep(runId, step.id, state) }

    /** Checklist mode: a tap toggles between done and to do. */
    fun toggle(step: RunStep) = setStep(step, if (step.state == StepState.DONE) StepState.PENDING else StepState.DONE)

    fun addStep(title: String) = perform { runs.addStep(runId, title) }

    fun removeStep(step: RunStep) = perform { runs.removeStep(runId, step.id) }

    fun moveStep(step: RunStep, offset: Int) = perform { runs.moveStep(runId, step.id, offset) }

    fun changeVariant(variant: Variant) = perform(Res.string.run_variant_changed) { runs.changeVariant(runId, variant) }

    fun applyTemplate() = perform { runs.applyTemplate(runId) }

    fun keepVersion() = perform { runs.keepVersion(runId) }

    fun saveToTemplate() = perform(Res.string.run_template_saved) { runs.saveToTemplate(runId) }

    fun pause() = perform { runs.pause(runId) }

    fun resume() = perform { runs.resume(runId) }

    fun finish(
        notes: String,
        declaration: RunDeclaration = RunDeclaration(),
        onDone: (RunState) -> Unit,
    ) =
        viewModelScope.launch {
            when (val outcome = runs.finish(runId, notes, declaration)) {
                is Outcome.Success -> onDone(outcome.value)
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }

    fun abandon(onDone: () -> Unit) =
        viewModelScope.launch {
            val outcome = runs.abandon(runId)
            if (outcome is Outcome.Success) onDone() else queue.reportFailure(outcome)
        }

    private fun perform(done: StringResource? = null, action: suspend () -> Outcome<*>) =
        viewModelScope.launch {
            val outcome = action()
            if (outcome is Outcome.Success &&
                done != null
            ) {
                queue.send(UserMessage(done))
            } else {
                queue.reportFailure(outcome)
            }
        }
}
