package it.matteopinna.myroutines.feature.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.nextPomodoro
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.conflict_busy
import it.matteopinna.myroutines.feature.timer.resources.error_forgotten_time
import it.matteopinna.myroutines.feature.timer.resources.preset_keep_one
import it.matteopinna.myroutines.feature.timer.resources.timer_discarded
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val STOP_TIMEOUT_MS = 5_000L
private const val MIN_COUNTDOWN_MINUTES = 1
private const val MAX_COUNTDOWN_MINUTES = 600
private const val NOTES_DEBOUNCE_MS = 500L
const val KEY_LAST_PRESET = "timer.last_preset"
private const val KEY_SHOW_SUMMARY = "timer.show_summary"

enum class TimerMode { STOPWATCH, COUNTDOWN, POMODORO }

/** What the user is setting up before pressing "Avvia". */
data class TimerSetup(
    val mode: TimerMode = TimerMode.POMODORO,
    val countdownMinutes: Int = 25,
    val title: String = "",
    val task: TaskOption? = null,
    val presetId: String? = null,
)

/** Screen-only state that is not in the database. */
private data class LocalState(
    val setup: TimerSetup = TimerSetup(),
    val conflict: TaskOption? = null,
    /** Keeps the series open after a break until the user starts the next work or closes it. */
    val dismissedSeries: String? = null,
    val dismissedForgotten: String? = null,
    val summaryId: String? = null,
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
    val presets: List<TimerPreset>,
    val preset: TimerPreset?,
    /** The user said a long-running timer is fine: do not ask again for this session. */
    val forgottenDismissed: Boolean,
    /** Other sessions still open, after offline starts on two devices (ADR 0009): the user decides about each. */
    val others: List<TimerSession> = emptyList(),
) {
    /** The preset of the Pomodoro offered in [next]. */
    val nextPreset: TimerPreset? get() = presets.firstOrNull { it.id == next?.presetId } ?: preset
}

class TimerViewModel(
    private val timer: TimerRepository,
    private val activities: ActivityRepository,
    private val presets: PresetRepository,
    taskOptions: TaskOptions,
    private val settings: KeyValueStore,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    fun now(): Instant = clock.now()

    private val queue = MessageQueue()
    val messages = queue.messages
    private val local = MutableStateFlow(LocalState())
    private val tasks = taskOptions.observeOpen()
    private var notesJob: Job? = null

    private val presetState =
        combine(presets.observeAll(), settings.observe(KEY_LAST_PRESET)) { all, lastId -> all to lastId }

    private val activeAndOthers =
        combine(timer.observeActive(), timer.observeOthers()) { active, others ->
            active to
                others
        }

    val state: StateFlow<TimerUiState?> =
        combine(activeAndOthers, timer.observeLastEnded(), tasks, presetState, local) {
            (active, others),
            last,
            openTasks,
            (allPresets, lastPresetId),
            ui,
            ->
            val next =
                nextPomodoro(last, clock.now())?.takeIf { it.seriesId != ui.dismissedSeries && active == null }
            val chosenId = ui.setup.presetId ?: lastPresetId
            TimerUiState(
                active = active,
                next = next,
                nextCycle = next?.let { timer.workCountInSeries(it.seriesId) + 1 } ?: 1,
                setup = ui.setup,
                tasks = openTasks,
                conflict = ui.conflict,
                presets = allPresets,
                preset = allPresets.firstOrNull { it.id == chosenId } ?: allPresets.firstOrNull(),
                forgottenDismissed = active != null && active.id == ui.dismissedForgotten,
                others = others,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** The session just closed, for the summary (spec §6 Session summary). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val summary: StateFlow<Activity?> =
        local
            .map { it.summaryId }
            .flatMapLatest { id -> if (id == null) flowOf(null) else activities.observe(id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun updateSetup(transform: (TimerSetup) -> TimerSetup) =
        local.update {
            it.copy(
                setup = transform(it.setup),
            )
        }

    fun selectMode(mode: TimerMode) = updateSetup { it.copy(mode = mode) }

    fun setCountdownMinutes(minutes: Int) =
        updateSetup { it.copy(countdownMinutes = minutes.coerceIn(MIN_COUNTDOWN_MINUTES, MAX_COUNTDOWN_MINUTES)) }

    fun setTitle(title: String) = updateSetup { it.copy(title = title) }

    /** Linking a task also names the session after it, unless the user already typed something else. */
    fun selectTask(task: TaskOption?) =
        updateSetup { current ->
            val keepTitle = current.title.isNotBlank() && current.title != current.task?.title
            current.copy(task = task, title = if (keepTitle) current.title else task?.title.orEmpty())
        }

    fun selectPreset(preset: TimerPreset) {
        updateSetup { it.copy(presetId = preset.id) }
        viewModelScope.launch { settings.put(KEY_LAST_PRESET, preset.id) }
    }

    fun savePreset(preset: TimerPreset, onSaved: () -> Unit) =
        viewModelScope.launch {
            when (val outcome = presets.save(preset)) {
                is Outcome.Success -> {
                    onSaved()
                    selectPreset(preset.copy(id = outcome.value))
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }

    fun deletePreset(preset: TimerPreset, onDeleted: () -> Unit) =
        viewModelScope.launch {
            val outcome = presets.delete(preset.id)
            when {
                outcome is Outcome.Success -> {
                    onDeleted()
                    updateSetup { it.copy(presetId = null) }
                }

                outcome is Outcome.Failure && outcome.error is AppError.Conflict -> {
                    queue.send(UserMessage(Res.string.preset_keep_one))
                }

                else -> {
                    queue.reportFailure(outcome)
                }
            }
        }

    fun start() {
        val current = state.value ?: return
        val setup = current.setup
        val request =
            when (setup.mode) {
                TimerMode.STOPWATCH -> {
                    TimerRequest(TimerKind.STOPWATCH, setup.title, setup.task?.id, target = null)
                }

                TimerMode.COUNTDOWN -> {
                    TimerRequest(TimerKind.COUNTDOWN, setup.title, setup.task?.id, setup.countdownMinutes.minutes)
                }

                TimerMode.POMODORO -> {
                    val preset = current.preset ?: TimerPreset.BUILT_IN.first()
                    workRequest(setup.title, setup.task?.id, preset, seriesId = ids.newId(), cycle = 1)
                }
            }
        launchStart(request)
    }

    fun startNextPomodoro() {
        val current = state.value ?: return
        val next = current.next ?: return
        val preset = current.nextPreset ?: TimerPreset.BUILT_IN.first()
        launchStart(workRequest(next.title, next.taskId, preset, next.seriesId, current.nextCycle))
    }

    private fun workRequest(title: String, taskId: String?, preset: TimerPreset, seriesId: String, cycle: Int) =
        TimerRequest(
            kind = TimerKind.POMODORO_WORK,
            title = title,
            taskId = taskId,
            target = preset.settings.work,
            seriesId = seriesId,
            cycle = cycle,
            presetId = preset.id,
            autoEnd = preset.autoStartBreak,
        )

    fun endSeries() = local.update { it.copy(dismissedSeries = state.value?.next?.seriesId) }

    fun pause(session: TimerSession) = perform { timer.pause(session.id) }

    fun resume(session: TimerSession) = perform { timer.resume(session.id) }

    fun finish(session: TimerSession) = viewModelScope.launch { afterEnd(timer.finish(session.id)) }

    fun startBreak(session: TimerSession) = viewModelScope.launch { afterEnd(timer.startBreak(session.id)) }

    fun discard(session: TimerSession) =
        viewModelScope.launch {
            val outcome = timer.discard(session.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.timer_discarded))
            } else {
                queue.reportFailure(outcome)
            }
        }

    fun markInterruption(session: TimerSession, category: InterruptionCategory) =
        perform { timer.markInterruption(session.id, category, reason = null) }

    /** Notes typed during the session; saved shortly after typing stops. */
    fun updateNotes(session: TimerSession, notes: String) {
        notesJob?.cancel()
        notesJob =
            viewModelScope.launch {
                delay(NOTES_DEBOUNCE_MS)
                queue.reportFailure(timer.updateNotes(session.id, notes))
            }
    }

    /** Ends a forgotten timer at the last time [time] came round, today or yesterday. */
    fun finishForgottenAt(session: TimerSession, time: LocalTime) =
        viewModelScope.launch {
            val zone = zones.current()
            val now = clock.now()
            val today = now.toLocalDateTime(zone).date
            var at = LocalDateTime(today, time).toInstant(zone)
            if (at > now) at = LocalDateTime(today.minus(DatePeriod(days = 1)), time).toInstant(zone)
            when (val outcome = timer.finishAt(session.id, at)) {
                is Outcome.Success -> showSummary(outcome.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.error_forgotten_time))
            }
        }

    /** Ends another open session at its last command: no time is added for when nobody was looking (ADR 0009). */
    fun finishAtLastCommand(session: TimerSession) =
        viewModelScope.launch { afterEnd(timer.finishAt(session.id, session.lastEventAt)) }

    fun dismissForgotten(session: TimerSession) = local.update { it.copy(dismissedForgotten = session.id) }

    fun saveSummary(activity: Activity, outcome: ActivityOutcome, notes: String, hideFromNowOn: Boolean) =
        viewModelScope.launch {
            local.update { it.copy(summaryId = null) }
            if (hideFromNowOn) settings.put(KEY_SHOW_SUMMARY, "false")
            if (outcome != activity.outcome || notes != activity.notes) {
                queue.reportFailure(activities.annotate(activity.id, outcome, notes))
            }
        }

    fun dismissSummary() = local.update { it.copy(summaryId = null) }

    /** Called when the user asks to time a task from elsewhere in the app. */
    fun prepareForTask(taskId: String) =
        viewModelScope.launch {
            val task = tasks.first().firstOrNull { it.id == taskId } ?: return@launch
            if (timer.observeActive().first() != null) {
                local.update { it.copy(conflict = task) }
            } else {
                updateSetup { it.copy(task = task, title = task.title) }
            }
        }

    fun dismissConflict() = local.update { it.copy(conflict = null) }

    /** Stops the active timer (its time goes to the ledger) and starts one for the waiting task. */
    fun stopActiveAndStartConflicting() =
        viewModelScope.launch {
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
            updateSetup { it.copy(task = task, title = task.title) }
            state.first { it?.setup?.task?.id == task.id }
            start()
        }

    private suspend fun afterEnd(outcome: Outcome<String?>) {
        when (outcome) {
            is Outcome.Success -> showSummary(outcome.value)
            is Outcome.Failure -> queue.reportFailure(outcome)
        }
    }

    private suspend fun showSummary(activityId: String?) {
        if (activityId == null) return
        if (settings.observe(KEY_SHOW_SUMMARY).first() == "false") return
        local.update { it.copy(summaryId = activityId) }
    }

    private fun launchStart(request: TimerRequest) =
        viewModelScope.launch {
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

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }
}
