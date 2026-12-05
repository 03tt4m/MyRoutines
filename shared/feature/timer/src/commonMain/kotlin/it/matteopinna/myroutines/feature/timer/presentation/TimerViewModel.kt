package it.matteopinna.myroutines.feature.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.timer_discarded
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val STOP_TIMEOUT_MS = 5_000L

private const val NOTES_DEBOUNCE_MS = 500L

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
    private val setupEdits = TimerSetupEdits(presets, settings, local, queue, viewModelScope)
    private val endings =
        TimerEndings(timer, activities, settings, clock, zones, local, queue, viewModelScope)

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
            buildTimerState(
                active,
                others,
                last,
                openTasks,
                allPresets,
                lastPresetId,
                ui,
                clock.now(),
                timer::workCountInSeries,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val starts = TimerStarts(timer, ids, tasks, state, local, setupEdits, queue, viewModelScope)

    /** The session just closed, for the summary (spec §6 Session summary). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val summary: StateFlow<Activity?> =
        local
            .map { it.summaryId }
            .flatMapLatest { id -> if (id == null) flowOf(null) else activities.observe(id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun selectMode(mode: TimerMode) = setupEdits.selectMode(mode)

    fun setCountdownMinutes(minutes: Int) = setupEdits.setCountdownMinutes(minutes)

    fun setTitle(title: String) = setupEdits.setTitle(title)

    /** Linking a task also names the session after it, unless the user already typed something else. */
    fun selectTask(task: TaskOption?) = setupEdits.selectTask(task)

    fun selectPreset(preset: TimerPreset) = setupEdits.selectPreset(preset)

    fun savePreset(preset: TimerPreset, onSaved: () -> Unit) = setupEdits.savePreset(preset, onSaved)

    fun deletePreset(preset: TimerPreset, onDeleted: () -> Unit) = setupEdits.deletePreset(preset, onDeleted)

    fun start() = starts.start()

    fun startNextPomodoro() = starts.startNextPomodoro()

    fun endSeries() = local.update { it.copy(dismissedSeries = state.value?.next?.seriesId) }

    fun pause(session: TimerSession) = perform { timer.pause(session.id) }

    fun resume(session: TimerSession) = perform { timer.resume(session.id) }

    fun finish(session: TimerSession) = endings.finish(session)

    fun startBreak(session: TimerSession) = endings.startBreak(session)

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
    fun finishForgottenAt(session: TimerSession, time: LocalTime) = endings.finishForgottenAt(session, time)

    /** Ends another open session at its last command: no time is added for when nobody was looking (ADR 0009). */
    fun finishAtLastCommand(session: TimerSession) = endings.finishAtLastCommand(session)

    fun dismissForgotten(session: TimerSession) = local.update { it.copy(dismissedForgotten = session.id) }

    fun saveSummary(activity: Activity, outcome: ActivityOutcome, notes: String, hideFromNowOn: Boolean) =
        endings.saveSummary(activity, outcome, notes, hideFromNowOn)

    fun dismissSummary() = endings.dismissSummary()

    /** Called when the user asks to time a task from elsewhere in the app. */
    fun prepareForTask(taskId: String) = starts.prepareForTask(taskId)

    fun dismissConflict() = starts.dismissConflict()

    /** Stops the active timer (its time goes to the ledger) and starts one for the waiting task. */
    fun stopActiveAndStartConflicting() = starts.stopActiveAndStartConflicting()

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }
}
