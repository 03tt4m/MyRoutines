package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.focus_notes_hint
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.skip_break
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

private val RING_SIZE = 260.dp
private val RING_STROKE = 10.dp

/** The big clock, inside a ring that fills towards the target when the session has one. */
@Composable
internal fun FocusClock(
    session: TimerSession,
    elapsed: Duration,
    clock: String,
    overtime: Boolean,
) {
    val target = session.target
    Box(Modifier.size(RING_SIZE), contentAlignment = Alignment.Center) {
        if (target != null && target.isPositive()) {
            CircularProgressIndicator(
                progress = { (elapsed / target).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = RING_STROKE,
                color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                clock,
                style = MaterialTheme.typography.displayLarge,
                color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
            )
            val status =
                when {
                    session.isPaused -> stringResource(Res.string.paused)
                    overtime -> stringResource(Res.string.overtime)
                    else -> null
                }
            if (status != null) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Pause or resume, and how the session ends, which depends on its kind. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusControls(
    session: TimerSession,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group, Alignment.CenterHorizontally),
    ) {
        if (session.isPaused) {
            Button(onClick = onResume) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Text(stringResource(Res.string.resume), Modifier.padding(start = 8.dp))
            }
        } else {
            FilledTonalButton(onClick = onPause) {
                Icon(TimerIcons.Pause, contentDescription = null)
                Text(stringResource(Res.string.pause), Modifier.padding(start = 8.dp))
            }
        }
        when (session.kind) {
            TimerKind.POMODORO_WORK -> {
                OutlinedButton(onClick = onStartBreak) { Text(stringResource(Res.string.start_break)) }
            }

            TimerKind.POMODORO_BREAK, TimerKind.POMODORO_LONG_BREAK -> {
                OutlinedButton(onClick = onFinish) { Text(stringResource(Res.string.skip_break)) }
            }

            TimerKind.STOPWATCH, TimerKind.COUNTDOWN, TimerKind.INTERVALS, TimerKind.PROGRESSIVE -> {
                OutlinedButton(onClick = onFinish) {
                    Icon(TimerIcons.Stop, contentDescription = null)
                    Text(stringResource(Res.string.stop), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Notes of the running session and, for a task, its checklist. */
@Composable
internal fun ColumnScope.FocusNotes(
    notes: String,
    taskId: String?,
    taskChecklist: @Composable (String) -> Unit,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = notes,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.field_notes)) },
        placeholder = { Text(stringResource(Res.string.focus_notes_hint)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    taskId?.let { taskId ->
        Box(Modifier.fillMaxWidth()) { taskChecklist(taskId) }
    }
}
