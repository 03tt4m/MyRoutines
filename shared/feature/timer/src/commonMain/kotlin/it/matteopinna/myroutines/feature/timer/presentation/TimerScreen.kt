package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.conflict_stop_and_start
import it.matteopinna.myroutines.feature.timer.resources.conflict_text
import it.matteopinna.myroutines.feature.timer.resources.conflict_title
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

private val TWO_PANES_FROM = 1000.dp
private const val TICK_MS = 250L

/** Which ledger entry the dialog is editing; null id means a new manual entry. */
private data class Editing(
    val activity: Activity?,
)

/** Which preset the dialog is editing; null preset means a new one. */
private data class PresetEditing(
    val preset: TimerPreset?,
)

/**
 * Timer and Activity Ledger. Wide windows show them side by side; narrow ones stack them.
 * [startForTaskId] comes from "Avvia timer" on a task.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TimerScreen(
    title: String,
    modifier: Modifier = Modifier,
    startForTaskId: String? = null,
    onStartForTaskHandled: () -> Unit = {},
    onFocusModeChange: (Boolean) -> Unit = {},
    /** Asks to open Focus on the running timer (global shortcut); ignored when nothing is running. */
    focusRequest: Boolean = false,
    onFocusRequestHandled: () -> Unit = {},
    taskChecklist: @Composable (String) -> Unit = {},
) {
    val timerViewModel = koinViewModel<TimerViewModel>()
    val logViewModel = koinViewModel<ActivityLogViewModel>()
    val timerState by timerViewModel.state.collectAsStateWithLifecycle()
    val logState by logViewModel.state.collectAsStateWithLifecycle()
    ShowMessages(timerViewModel.messages)
    ShowMessages(logViewModel.messages)
    val summary by timerViewModel.summary.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Editing?>(null) }
    var presetEditing by remember { mutableStateOf<PresetEditing?>(null) }
    var focusRequested by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(startForTaskId) {
        if (startForTaskId != null) {
            timerViewModel.prepareForTask(startForTaskId)
            onStartForTaskHandled()
        }
    }

    val hasActive = timerState?.active != null
    LaunchedEffect(focusRequest, timerState != null, hasActive) {
        if (focusRequest && timerState != null) {
            if (hasActive) focusRequested = true
            onFocusRequestHandled()
        }
    }

    val running = timerState?.active?.isPaused == false
    val now = rememberNow(ticking = running, now = timerViewModel::now)
    val spacing = AppTheme.spacing

    // Focus stays on across Pomodoro phases and closes when no timer is left.
    val noTimer = timerState != null && timerState?.active == null
    LaunchedEffect(noTimer) { if (noTimer) focusRequested = false }
    val focusSession = timerState?.active?.takeIf { focusRequested }
    LaunchedEffect(focusSession != null) { onFocusModeChange(focusSession != null) }
    DisposableEffect(Unit) { onDispose { onFocusModeChange(false) } }
    if (focusSession != null) {
        BackHandler { focusRequested = false }
        FocusView(
            session = focusSession,
            now = now,
            onExit = { focusRequested = false },
            onPause = { timerViewModel.pause(focusSession) },
            onResume = { timerViewModel.resume(focusSession) },
            onFinish = { timerViewModel.finish(focusSession) },
            onStartBreak = { timerViewModel.startBreak(focusSession) },
            onInterruption = { timerViewModel.markInterruption(focusSession, it) },
            onNotesChange = { timerViewModel.updateNotes(focusSession, it) },
            taskChecklist = taskChecklist,
            modifier = modifier,
        )
        TimerDialogs(timerState, summary, presetEditing, timerViewModel, onPresetDone = { presetEditing = null })
        return
    }

    val timerPane: @Composable () -> Unit = {
        timerState?.let { state ->
            TimerPane(
                state = state,
                now = now,
                viewModel = timerViewModel,
                onEditPreset = { presetEditing = PresetEditing(it) },
                onFocus = { focusRequested = true },
            )
        }
    }
    val logPane: @Composable () -> Unit = {
        logState?.let { log ->
            ActivityLog(
                state = log,
                onPreviousDay = logViewModel::previousDay,
                onNextDay = logViewModel::nextDay,
                onToday = logViewModel::goToToday,
                onAdd = { editing = Editing(null) },
                onOpen = { editing = Editing(it) },
            )
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        if (twoPanes) {
            Column(Modifier.fillMaxSize().padding(horizontal = spacing.pageHorizontal)) {
                PageHeader(title = title)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                    Column(
                        Modifier.weight(1f).widthIn(max = 620.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
                    ) {
                        timerPane()
                        Spacer(Modifier.height(32.dp))
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        logPane()
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageHorizontal),
                verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
            ) {
                PageHeader(title = title)
                timerPane()
                logPane()
                Spacer(Modifier.height(96.dp))
            }
        }
    }

    TimerDialogs(timerState, summary, presetEditing, timerViewModel, onPresetDone = { presetEditing = null })

    val conflict = timerState?.conflict
    val active = timerState?.active
    if (conflict != null && active != null) {
        AlertDialog(
            onDismissRequest = timerViewModel::dismissConflict,
            title = { Text(stringResource(Res.string.conflict_title)) },
            text = { Text(stringResource(Res.string.conflict_text, active.title.ifBlank { conflict.title })) },
            confirmButton = {
                TextButton(onClick = { timerViewModel.stopActiveAndStartConflicting() }) {
                    Text(stringResource(Res.string.conflict_stop_and_start))
                }
            },
            dismissButton = {
                TextButton(onClick = timerViewModel::dismissConflict) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }

    val currentEditing = editing
    val log = logState
    if (currentEditing != null && log != null) {
        ActivityDialog(
            initial = currentEditing.activity,
            day = log.day,
            isToday = log.day == log.today,
            tasks = log.tasks,
            now = timerViewModel.now(),
            onDismiss = { editing = null },
            onSave = { draft, reason ->
                val existing = currentEditing.activity
                if (existing == null) {
                    logViewModel.add(draft) { editing = null }
                } else {
                    logViewModel.correct(existing.id, draft, reason) { editing = null }
                }
            },
            onDelete =
                currentEditing.activity?.let { existing ->
                    {
                        editing = null
                        logViewModel.delete(existing.id)
                    }
                },
        )
    }
}

/** Current time for the display only; the timer itself never depends on these ticks. */
@Composable
internal fun rememberNow(ticking: Boolean, now: () -> Instant): Instant {
    var current by remember { mutableStateOf(now()) }
    LaunchedEffect(ticking) {
        current = now()
        while (ticking) {
            delay(TICK_MS)
            current = now()
        }
    }
    return current
}

/** Dialogs shared by the normal and the focus layout. */
@Composable
private fun TimerDialogs(
    state: TimerUiState?,
    summary: Activity?,
    presetEditing: PresetEditing?,
    viewModel: TimerViewModel,
    onPresetDone: () -> Unit,
) {
    if (presetEditing != null && state != null) {
        PresetDialog(
            initial = presetEditing.preset,
            canDelete = presetEditing.preset != null && state.presets.size > 1,
            onDismiss = onPresetDone,
            onSave = { viewModel.savePreset(it, onSaved = onPresetDone) },
            onDelete = { viewModel.deletePreset(it, onDeleted = onPresetDone) },
        )
    }
    if (summary != null) {
        SummaryDialog(
            activity = summary,
            onSave = { outcome, notes, hide -> viewModel.saveSummary(summary, outcome, notes, hide) },
            onDismiss = viewModel::dismissSummary,
        )
    }
}

@Composable
private fun TimerPane(
    state: TimerUiState,
    now: Instant,
    viewModel: TimerViewModel,
    onEditPreset: (TimerPreset?) -> Unit,
    onFocus: () -> Unit,
) {
    val active = state.active
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        state.others.forEach { other ->
            OtherTimerCard(
                session = other,
                onStopAtLast = { viewModel.finishAtLastCommand(other) },
                onStopNow = { viewModel.finish(other) },
                onDiscard = { viewModel.discard(other) },
            )
        }
        if (active != null) {
            if (active.looksForgotten(now) && !state.forgottenDismissed) {
                ForgottenTimerCard(
                    session = active,
                    now = now,
                    onEndAt = { viewModel.finishForgottenAt(active, it) },
                    onFine = { viewModel.dismissForgotten(active) },
                )
            }
            ActiveTimerCard(
                session = active,
                now = now,
                onPause = { viewModel.pause(active) },
                onResume = { viewModel.resume(active) },
                onFinish = { viewModel.finish(active) },
                onStartBreak = { viewModel.startBreak(active) },
                onDiscard = { viewModel.discard(active) },
                onInterruption = { viewModel.markInterruption(active, it) },
                onFocus = onFocus,
            )
        } else {
            state.next?.let { next ->
                NextPomodoroCard(
                    next = next,
                    cycle = state.nextCycle,
                    pomodoro = state.nextPreset?.settings ?: PomodoroSettings(),
                    onStart = viewModel::startNextPomodoro,
                    onEndSeries = viewModel::endSeries,
                )
            }
            SetupCard(
                setup = state.setup,
                tasks = state.tasks,
                presets = state.presets,
                preset = state.preset,
                onPresetSelected = viewModel::selectPreset,
                onEditPreset = onEditPreset,
                onModeSelected = viewModel::selectMode,
                onMinutesChange = viewModel::setCountdownMinutes,
                onTitleChange = viewModel::setTitle,
                onTaskSelected = viewModel::selectTask,
                onStart = viewModel::start,
            )
        }
    }
}
