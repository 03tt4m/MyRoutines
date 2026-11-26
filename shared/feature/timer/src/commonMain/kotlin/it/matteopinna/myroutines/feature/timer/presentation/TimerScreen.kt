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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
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

/**
 * Timer and Activity Ledger. Wide windows show them side by side; narrow ones stack them.
 * [startForTaskId] comes from "Avvia timer" on a task.
 */
@Composable
fun TimerScreen(
    title: String,
    modifier: Modifier = Modifier,
    startForTaskId: String? = null,
    onStartForTaskHandled: () -> Unit = {},
) {
    val timerViewModel = koinViewModel<TimerViewModel>()
    val logViewModel = koinViewModel<ActivityLogViewModel>()
    val timerState by timerViewModel.state.collectAsStateWithLifecycle()
    val logState by logViewModel.state.collectAsStateWithLifecycle()
    ShowMessages(timerViewModel.messages)
    ShowMessages(logViewModel.messages)
    var editing by remember { mutableStateOf<Editing?>(null) }

    LaunchedEffect(startForTaskId) {
        if (startForTaskId != null) {
            timerViewModel.prepareForTask(startForTaskId)
            onStartForTaskHandled()
        }
    }

    val running = timerState?.active?.isPaused == false
    val now = rememberNow(ticking = running, now = timerViewModel::now)
    val spacing = AppTheme.spacing

    val timerPane: @Composable () -> Unit = {
        timerState?.let { TimerPane(it, now, timerViewModel) }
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
private fun rememberNow(ticking: Boolean, now: () -> Instant): Instant {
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

@Composable
private fun TimerPane(state: TimerUiState, now: Instant, viewModel: TimerViewModel) {
    val active = state.active
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        if (active != null) {
            ActiveTimerCard(
                session = active,
                now = now,
                pomodoro = viewModel.pomodoro,
                onPause = { viewModel.pause(active) },
                onResume = { viewModel.resume(active) },
                onFinish = { viewModel.finish(active) },
                onStartBreak = { viewModel.startBreak(active) },
                onDiscard = { viewModel.discard(active) },
            )
        } else {
            state.next?.let { next ->
                NextPomodoroCard(
                    next = next,
                    cycle = state.nextCycle,
                    pomodoro = viewModel.pomodoro,
                    onStart = viewModel::startNextPomodoro,
                    onEndSeries = viewModel::endSeries,
                )
            }
            SetupCard(
                setup = state.setup,
                tasks = state.tasks,
                pomodoro = viewModel.pomodoro,
                onModeSelected = viewModel::selectMode,
                onMinutesChange = viewModel::setCountdownMinutes,
                onTitleChange = viewModel::setTitle,
                onTaskSelected = viewModel::selectTask,
                onStart = viewModel::start,
            )
        }
    }
}
