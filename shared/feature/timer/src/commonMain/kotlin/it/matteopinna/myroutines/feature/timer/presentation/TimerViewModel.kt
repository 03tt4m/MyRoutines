package it.matteopinna.myroutines.feature.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.nextPomodoro
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.conflict_busy
import it.matteopinna.myroutines.feature.timer.resources.timer_discarded
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val STOP_TIMEOUT_MS = 5_000L
private const val MIN_COUNTDOWN_MINUTES = 1
private const val MAX_COUNTDOWN_MINUTES = 600

enum class TimerMode { STOPWATCH, COUNTDOWN, POMODORO }

/** What the user is setting up before pressing "Avvia". */
data class TimerSetup(
    val mode: TimerMode = TimerMode.POMODORO,
    val countdownMinutes: Int = 25,
    val title: String = "",
    val task: TaskOption? = null,
)

data class TimerUiState(
    val active: TimerSession?,
    val next: NextPomodoro?,
    /** Cycle number the next work session of [next] will have. */
    val nextCycle: Int,
    val setup: TimerSetup,
    val tasks: List<TaskOption>,
    /** A task the user wants to time while another timer is still active. */
    val conflict: TaskOption?,
)

class TimerViewModel(
    private val timer: TimerRepository,
    taskOptions: TaskOptions,
    private val ids: IdGenerator,
    private val clock: Clock,
) : ViewModel() {
    val pomodoro = PomodoroSettings()

    fun now(): Instant = clock.now()

    private val queue = MessageQueue()
    val messages = queue.messages
    private val setup = MutableStateFlow(TimerSetup())
    private val conflict = MutableStateFlow<TaskOption?>(null)
    private val tasks = taskOptions.observeOpen()

    // Keeps the series open after a break until the user starts the next work or closes it.
    private val dismissedSeries = MutableStateFlow<String?>(null)

    val state: StateFlow<TimerUiState?> =
        combine(
            timer.observeActive(),
            combine(timer.observeLastEnded(), dismissedSeries) { last, dismissed ->
                nextPomodoro(last, clock.now())?.takeIf { it.seriesId != dismissed }
            },
            setup,
            tasks,
            conflict,
        ) { active, next, currentSetup, openTasks, pendingTask ->
            TimerUiState(
                active = active,
                next = next.takeIf { active == null },
                nextCycle = next?.let { timer.workCountInSeries(it.seriesId) + 1 } ?: 1,
                setup = currentSetup,
                tasks = openTasks,
                conflict = pendingTask,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        // Self-ending timers end at the exact instant they reach the target, also when that happened
        // while the app was closed. The wait only decides when the screen learns about it.
        viewModelScope.launch {
            var scheduled: Job? = null
            timer.observeActive().collect { session ->
                scheduled?.cancel()
                val reachedAt = session?.targetReachedAt() ?: return@collect
                scheduled =
                    launch {
                        val wait = reachedAt - clock.now()
                        if (wait.isPositive()) delay(wait)
                        timer.settle(clock.now())
                    }
            }
        }
    }

    fun selectMode(mode: TimerMode) = setup.update { it.copy(mode = mode) }

    fun setCountdownMinutes(minutes: Int) =
        setup.update { it.copy(countdownMinutes = minutes.coerceIn(MIN_COUNTDOWN_MINUTES, MAX_COUNTDOWN_MINUTES)) }

    fun setTitle(title: String) = setup.update { it.copy(title = title) }

    /** Linking a task also names the session after it, unless the user already typed something else. */
    fun selectTask(task: TaskOption?) =
        setup.update { current ->
            val keepTitle = current.title.isNotBlank() && current.title != current.task?.title
            current.copy(task = task, title = if (keepTitle) current.title else task?.title.orEmpty())
        }

    fun start() {
        val current = setup.value
        val request =
            when (current.mode) {
                TimerMode.STOPWATCH -> {
                    TimerRequest(TimerKind.STOPWATCH, current.title, current.task?.id, target = null)
                }

                TimerMode.COUNTDOWN -> {
                    TimerRequest(
                        TimerKind.COUNTDOWN,
                        current.title,
                        current.task?.id,
                        target = current.countdownMinutes.minutes,
                    )
                }

                TimerMode.POMODORO -> {
                    TimerRequest(
                        TimerKind.POMODORO_WORK,
                        current.title,
                        current.task?.id,
                        target = pomodoro.work,
                        seriesId = ids.newId(),
                        cycle = 1,
                    )
                }
            }
        launchStart(request)
    }

    fun startNextPomodoro() {
        val next = state.value?.next ?: return
        val cycle = state.value?.nextCycle ?: 1
        launchStart(
            TimerRequest(TimerKind.POMODORO_WORK, next.title, next.taskId, pomodoro.work, next.seriesId, cycle),
        )
    }

    fun endSeries() {
        dismissedSeries.value = state.value?.next?.seriesId
    }

    fun pause(session: TimerSession) = perform { timer.pause(session.id) }

    fun resume(session: TimerSession) = perform { timer.resume(session.id) }

    fun finish(session: TimerSession) = perform { timer.finish(session.id) }

    fun startBreak(session: TimerSession) = perform { timer.startBreak(session.id, pomodoro) }

    fun discard(session: TimerSession) =
        viewModelScope.launch {
            val outcome = timer.discard(session.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.timer_discarded),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }

    /** Called when the user asks to time a task from elsewhere in the app. */
    fun prepareForTask(taskId: String) =
        viewModelScope.launch {
            val task = tasks.first().firstOrNull { it.id == taskId } ?: return@launch
            if (timer.observeActive().first() != null) {
                conflict.value = task
            } else {
                setup.update { it.copy(task = task, title = task.title) }
            }
        }

    fun dismissConflict() {
        conflict.value = null
    }

    /** Stops the active timer (its time goes to the ledger) and starts one for the waiting task. */
    fun stopActiveAndStartConflicting() =
        viewModelScope.launch {
            val task = conflict.value ?: return@launch
            conflict.value = null
            val active = timer.observeActive().first()
            if (active != null) {
                val stopped = timer.finish(active.id)
                if (stopped is Outcome.Failure) {
                    queue.reportFailure(stopped)
                    return@launch
                }
            }
            setup.update { it.copy(task = task, title = task.title) }
            start()
        }

    private fun launchStart(request: TimerRequest) =
        viewModelScope.launch {
            val outcome = timer.start(request)
            when {
                outcome is Outcome.Success -> {
                    dismissedSeries.value = null
                }

                outcome is Outcome.Failure && outcome.error is AppError.Conflict -> {
                    queue.send(
                        UserMessage(Res.string.conflict_busy),
                    )
                }

                else -> {
                    queue.reportFailure(outcome)
                }
            }
        }

    private fun perform(action: suspend () -> Outcome<*>) =
        viewModelScope.launch { queue.reportFailure(action()) }
}
