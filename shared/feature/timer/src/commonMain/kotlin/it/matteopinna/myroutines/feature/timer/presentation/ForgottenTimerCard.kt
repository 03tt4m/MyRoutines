package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.data.defaultTitle
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.forgotten_fine
import it.matteopinna.myroutines.feature.timer.resources.forgotten_pick_end
import it.matteopinna.myroutines.feature.timer.resources.forgotten_text
import it.matteopinna.myroutines.feature.timer.resources.forgotten_title
import it.matteopinna.myroutines.feature.timer.resources.other_timer_discard
import it.matteopinna.myroutines.feature.timer.resources.other_timer_stop_last
import it.matteopinna.myroutines.feature.timer.resources.other_timer_stop_now
import it.matteopinna.myroutines.feature.timer.resources.other_timer_text
import it.matteopinna.myroutines.feature.timer.resources.other_timer_title
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Instant

/** Shown when a timer has been running or paused for too long: the user decides, the app never guesses. */
@Composable
internal fun ForgottenTimerCard(
    session: TimerSession,
    now: Instant,
    onEndAt: (LocalTime) -> Unit,
    onFine: () -> Unit,
) {
    val zone = koinInject<ZoneProvider>().current()
    var picking by remember { mutableStateOf(false) }
    TimerCard {
        Text(
            stringResource(Res.string.forgotten_title),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.semanticColors.warning,
        )
        Text(
            stringResource(
                Res.string.forgotten_text,
                timeText(session.startedAt, zone),
                durationText(now - session.startedAt),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilledTonalButton(onClick = { picking = true }) { Text(stringResource(Res.string.forgotten_pick_end)) }
            TextButton(onClick = onFine) { Text(stringResource(Res.string.forgotten_fine)) }
        }
    }
    if (picking) {
        // The last command is the earliest valid end, so it is the most likely answer.
        val initial = session.lastEventAt.toLocalDateTime(zone).time
        TimePickDialog(
            title = stringResource(Res.string.forgotten_pick_end),
            initial = initial,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onEndAt(it)
            },
        )
    }
}

/**
 * Another session still open after offline starts on two devices (ADR 0009). It is never ended by itself:
 * the user stops it at its last command (no time added), now, or throws it away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OtherTimerCard(
    session: TimerSession,
    onStopAtLast: () -> Unit,
    onStopNow: () -> Unit,
    onDiscard: () -> Unit,
) {
    val zone = koinInject<ZoneProvider>().current()
    TimerCard {
        Text(
            stringResource(Res.string.other_timer_title),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.semanticColors.warning,
        )
        Text(
            stringResource(
                Res.string.other_timer_text,
                session.title.ifBlank { session.kind.defaultTitle() },
                timeText(session.startedAt, zone),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilledTonalButton(onClick = onStopAtLast) { Text(stringResource(Res.string.other_timer_stop_last)) }
            TextButton(onClick = onStopNow) { Text(stringResource(Res.string.other_timer_stop_now)) }
            TextButton(onClick = onDiscard) { Text(stringResource(Res.string.other_timer_discard)) }
        }
    }
}
