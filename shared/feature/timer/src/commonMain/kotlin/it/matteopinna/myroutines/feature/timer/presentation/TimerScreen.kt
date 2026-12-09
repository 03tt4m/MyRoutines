package it.matteopinna.myroutines.feature.timer.presentation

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import org.koin.compose.viewmodel.koinViewModel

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
                onEditPreset = { presetEditing = PresetEditing(it, newPlan = state.setup.mode == TimerMode.INTERVALS) },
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

    // Adding or correcting an entry takes the whole page; the timer comes back on Salva or Annulla.
    if (editing == null || logState == null) TimerLayout(title, timerPane, logPane, modifier)

    TimerDialogs(timerState, summary, presetEditing, timerViewModel, onPresetDone = { presetEditing = null })

    TimerConflictDialog(timerState, timerViewModel)
    ActivityEditingDialog(editing, logState, timerViewModel, logViewModel) { editing = null }
}
