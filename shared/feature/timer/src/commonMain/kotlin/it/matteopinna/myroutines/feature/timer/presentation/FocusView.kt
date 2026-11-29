package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.focus_exit
import it.matteopinna.myroutines.feature.timer.resources.focus_notes_hint
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.skip_break
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private val RING_SIZE = 260.dp
private val RING_STROKE = 10.dp

/**
 * Full-screen focus on the running session (spec §6 Focus mode): the clock, the few controls that
 * matter, the notes and, when the session is for a task, its checklist. Navigation is hidden by the shell.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusView(
    session: TimerSession,
    now: Instant,
    onExit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
    onInterruption: (InterruptionCategory) -> Unit,
    onNotesChange: (String) -> Unit,
    taskChecklist: @Composable (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val elapsed = session.elapsedAt(now)
    val remaining = session.remainingAt(now)
    val overtime = remaining != null && remaining.isNegative()
    val clock =
        when {
            remaining == null -> clockText(elapsed)
            overtime -> "+" + clockText(-remaining)
            else -> clockText(remaining, roundUp = true)
        }
    val target = session.target
    // Typed text lives here: the saved value comes back late (debounced) and must not move the cursor.
    var notes by remember(session.id) { mutableStateOf(session.notes) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.pageHorizontal, vertical = AppTheme.spacing.pageTop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                kindLabel(session),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onExit) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.focus_exit))
            }
        }
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (session.title.isNotBlank()) {
                Text(
                    session.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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

                    TimerKind.STOPWATCH, TimerKind.COUNTDOWN -> {
                        OutlinedButton(onClick = onFinish) {
                            Icon(TimerIcons.Stop, contentDescription = null)
                            Text(stringResource(Res.string.stop), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            if (session.isPaused) {
                InterruptionPicker(selected = session.openInterruption?.category, onSelected = onInterruption)
            }

            if (!session.kind.isBreak) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        onNotesChange(it)
                    },
                    label = { Text(stringResource(Res.string.field_notes)) },
                    placeholder = { Text(stringResource(Res.string.focus_notes_hint)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                session.taskId?.let { taskId ->
                    Box(Modifier.fillMaxWidth()) { taskChecklist(taskId) }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
