package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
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
import it.matteopinna.myroutines.feature.timer.resources.start
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveTimerCard(
    session: TimerSession,
    now: Instant,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
    onDiscard: () -> Unit,
    onInterruption: (InterruptionCategory) -> Unit,
    onFocus: (() -> Unit)?,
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

    TimerCard {
        Text(
            kindLabel(session),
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
            clock,
            style = MaterialTheme.typography.displayLarge,
            color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
        )
        if (target != null && target.isPositive()) {
            LinearProgressIndicator(
                progress = { (elapsed / target).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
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

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            when (session.kind) {
                TimerKind.POMODORO_WORK -> {
                    Button(onClick = onStartBreak) { Text(stringResource(Res.string.start_break)) }
                }

                TimerKind.POMODORO_BREAK, TimerKind.POMODORO_LONG_BREAK -> {
                    Button(onClick = onFinish) { Text(stringResource(Res.string.skip_break)) }
                }

                TimerKind.STOPWATCH, TimerKind.COUNTDOWN -> {}
            }
            if (session.isPaused) {
                IconLabelButton(Icons.Rounded.PlayArrow, Res.string.resume, onResume)
            } else {
                IconLabelButton(TimerIcons.Pause, Res.string.pause, onPause)
            }
            if (!session.kind.isBreak) {
                OutlinedButton(onClick = onFinish) {
                    Icon(TimerIcons.Stop, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Text(
                        stringResource(Res.string.stop),
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
            if (onFocus != null) {
                Button(
                    onClick = onFocus,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                ) {
                    Text(
                        text = stringResource(Res.string.focus_open),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            TextButton(onClick = onDiscard) { Text(stringResource(Res.string.discard)) }
        }
    }
}

@Composable
private fun IconLabelButton(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(label), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}
