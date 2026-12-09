package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.start
import it.matteopinna.myroutines.feature.timer.resources.stop
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Compact timer for the Windows mini window: shows the running session with pause and stop,
 * or starts a new one with the setup last used in the Timer section.
 */
@Composable
fun MiniTimer(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<TimerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session = state?.active
    val now = rememberNow(ticking = session?.isPaused == false, now = viewModel::now)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (session == null) {
            Button(onClick = viewModel::start, enabled = state != null, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.start))
            }
            return@Column
        }
        val remaining = session.remainingAt(now)
        val overtime = remaining != null && remaining.isNegative()
        val clock =
            when {
                remaining == null -> clockText(session.elapsedAt(now))
                overtime -> "+" + clockText(-remaining)
                else -> clockText(remaining, roundUp = true)
            }
        Text(
            kindLabel(session, now),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (session.title.isNotBlank()) {
            Text(
                session.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            clock,
            style = MaterialTheme.typography.displayMedium,
            color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            if (session.isPaused) {
                Button(onClick = { viewModel.resume(session) }) { Text(stringResource(Res.string.resume)) }
            } else {
                Button(onClick = { viewModel.pause(session) }) { Text(stringResource(Res.string.pause)) }
            }
            if (!session.kind.isBreak) {
                OutlinedButton(onClick = { viewModel.finish(session) }) { Text(stringResource(Res.string.stop)) }
            }
        }
    }
}
