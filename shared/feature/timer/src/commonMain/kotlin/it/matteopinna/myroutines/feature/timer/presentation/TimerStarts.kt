package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.startRequest
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.conflict_busy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

/** Starting sessions: from the setup, the next Pomodoro, or a task asked for from elsewhere. */
internal class TimerStarts(
    private val timer: TimerRepository,
    private val ids: IdGenerator,
    private val tasks: Flow<List<TaskOption>>,
    private val state: StateFlow<TimerUiState?>,
    private val local: MutableStateFlow<LocalState>,
    private val setupEdits: TimerSetupEdits,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun start() {
        val current = state.value ?: return
        val setup = current.setup
        val request =
            when (setup.mode) {
                TimerMode.STOPWATCH -> {
                    TimerRequest(TimerKind.STOPWATCH, setup.title, setup.task?.id, target = null)
                }

                TimerMode.COUNTDOWN -> {
                    TimerRequest(
                        TimerKind.COUNTDOWN,
                        setup.title,
                        setup.task?.id,
                        setup.countdownMinutes.minutes,
                        sound = setup.countdownSound,
                    )
                }

                TimerMode.POMODORO -> {
                    val preset = current.preset ?: TimerPreset.BUILT_IN.first()
                    preset.startRequest(setup.title, setup.task?.id, seriesId = ids.newId())
                }

                TimerMode.INTERVALS -> {
                    val preset = current.preset ?: return
                    preset.startRequest(setup.title, setup.task?.id, seriesId = ids.newId())
                }
            }
        launchStart(request)
    }

    fun startNextPomodoro() {
        val current = state.value ?: return
        val next = current.next ?: return
        val preset = current.nextPreset ?: TimerPreset.BUILT_IN.first()
        launchStart(preset.startRequest(next.title, next.taskId, next.seriesId, current.nextCycle))
    }

    /** Called when the user asks to time a task from elsewhere in the app. */
    fun prepareForTask(taskId: String): Job =
        scope.launch {
            val task = tasks.first().firstOrNull { it.id == taskId } ?: return@launch
            if (timer.observeActive().first() != null) {
                local.update { it.copy(conflict = task) }
            } else {
                setupEdits.update { it.copy(task = task, title = task.title) }
            }
        }

    fun dismissConflict() = local.update { it.copy(conflict = null) }

    /** Stops the active timer (its time goes to the ledger) and starts one for the waiting task. */
    fun stopActiveAndStartConflicting(): Job =
        scope.launch {
            val task = local.value.conflict ?: return@launch
            local.update { it.copy(conflict = null) }
            val active = timer.observeActive().first()
            if (active != null) {
                val stopped = timer.finish(active.id)
                if (stopped is Outcome.Failure) {
                    queue.reportFailure(stopped)
                    return@launch
                }
            }
            setupEdits.update { it.copy(task = task, title = task.title) }
            state.first { it?.setup?.task?.id == task.id }
            start()
        }

    private fun launchStart(request: TimerRequest): Job =
        scope.launch {
            val outcome = timer.start(request)
            when {
                outcome is Outcome.Success -> {
                    local.update { it.copy(dismissedSeries = null) }
                }

                outcome is Outcome.Failure && outcome.error is AppError.Conflict -> {
                    queue.send(UserMessage(Res.string.conflict_busy))
                }

                else -> {
                    queue.reportFailure(outcome)
                }
            }
        }
}
