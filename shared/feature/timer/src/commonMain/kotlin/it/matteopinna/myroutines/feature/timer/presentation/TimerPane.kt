package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import kotlinx.coroutines.delay
import kotlin.time.Instant

private const val TICK_MS = 250L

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
internal fun TimerDialogs(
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
internal fun TimerPane(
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
