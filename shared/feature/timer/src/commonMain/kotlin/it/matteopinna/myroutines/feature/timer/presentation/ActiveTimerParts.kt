package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.discard
import it.matteopinna.myroutines.feature.timer.resources.focus_open
import it.matteopinna.myroutines.feature.timer.resources.interruptions_count
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.skip_break
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant

/** Kind, title, clock, progress and interruptions of the running session, as siblings of the card column. */
@Composable
internal fun TimerReadout(
    session: TimerSession,
    now: Instant,
    onInterruption: (InterruptionCategory) -> Unit,
) {
    val elapsed = session.elapsedAt(now)
    val remaining = session.remainingAt(now)
    val overtime = remaining != null && remaining.isNegative()
    val target = session.target
    Text(
        kindLabel(session, now),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    if (session.title.isNotBlank()) {
        Text(
            session.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Text(
        timerClock(elapsed, remaining),
        style = MaterialTheme.typography.displayLarge,
        color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
    )
    if (target != null && target.isPositive()) {
        LinearProgressIndicator(
            progress = { (elapsed / target).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    TimerStatus(session.isPaused, overtime)
    TimerInterruptions(session, onInterruption)
}

/** Counts up without a target; otherwise down, and then up again past it with a plus sign. */
private fun timerClock(
    elapsed: Duration,
    remaining: Duration?,
): String =
    when {
        remaining == null -> clockText(elapsed)
        remaining.isNegative() -> "+" + clockText(-remaining)
        else -> clockText(remaining, roundUp = true)
    }

@Composable
private fun TimerStatus(
    paused: Boolean,
    overtime: Boolean,
) {
    val status =
        when {
            paused -> stringResource(Res.string.paused)
            overtime -> stringResource(Res.string.overtime)
            else -> return
        }
    Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TimerInterruptions(
    session: TimerSession,
    onInterruption: (InterruptionCategory) -> Unit,
) {
    if (session.isPaused) {
        InterruptionPicker(selected = session.openInterruption?.category, onSelected = onInterruption)
    } else if (session.interruptions.isNotEmpty()) {
        Text(
            pluralStringResource(
                Res.plurals.interruptions_count,
                session.interruptions.size,
                session.interruptions.size,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimerCardButtons(
    session: TimerSession,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
    onDiscard: () -> Unit,
    onFocus: (() -> Unit)?,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        PomodoroButton(session.kind, onStartBreak, onFinish)
        if (session.isPaused) {
            IconLabelButton(Icons.Rounded.PlayArrow, Res.string.resume, onResume)
        } else {
            IconLabelButton(TimerIcons.Pause, Res.string.pause, onPause)
        }
        if (!session.kind.isBreak) StopButton(onFinish)
        if (onFocus != null) FocusButton(onFocus)
        TextButton(onClick = onDiscard) { Text(stringResource(Res.string.discard)) }
    }
}

@Composable
private fun PomodoroButton(
    kind: TimerKind,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
) {
    when (kind) {
        TimerKind.POMODORO_WORK -> {
            Button(onClick = onStartBreak) { Text(stringResource(Res.string.start_break)) }
        }

        TimerKind.POMODORO_BREAK, TimerKind.POMODORO_LONG_BREAK -> {
            Button(onClick = onSkipBreak) { Text(stringResource(Res.string.skip_break)) }
        }

        TimerKind.STOPWATCH, TimerKind.COUNTDOWN, TimerKind.INTERVALS, TimerKind.PROGRESSIVE -> {}
    }
}

@Composable
private fun StopButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Icon(TimerIcons.Stop, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(Res.string.stop), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
private fun FocusButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
    ) {
        Text(text = stringResource(Res.string.focus_open), style = MaterialTheme.typography.labelLarge)
    }
}
