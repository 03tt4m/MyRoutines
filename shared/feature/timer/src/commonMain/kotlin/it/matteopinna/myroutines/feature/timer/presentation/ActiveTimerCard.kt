package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.timer_other_device
import it.matteopinna.myroutines.feature.timer.resources.timer_ring_here
import it.matteopinna.myroutines.feature.timer.resources.timer_rings_elsewhere
import it.matteopinna.myroutines.feature.timer.resources.timer_rings_here
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Instant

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
    TimerCard {
        TimerReadout(session, now, onInterruption)
        if (session.deviceId.isNotBlank() && session.deviceId != koinInject<SyncOutbox>().deviceId()) {
            Hint(stringResource(Res.string.timer_other_device))
        }
        RingerRow(session)
        TimerCardButtons(session, onPause, onResume, onFinish, onStartBreak, onDiscard, onFocus)
    }
}

@Composable
internal fun IconLabelButton(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(label), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

/** Which device sounds the alerts. The one where the timer is opened takes over; the button gives it back. */
@Composable
private fun RingerRow(session: TimerSession) {
    val timer = koinInject<TimerRepository>()
    val me = koinInject<SyncOutbox>().deviceId()
    val scope = rememberCoroutineScope()
    val here = session.ringsOn(me)
    LaunchedEffect(session.id) { if (!here) timer.claimRinger(session.id) }
    Hint(stringResource(if (here) Res.string.timer_rings_here else Res.string.timer_rings_elsewhere))
    if (!here) {
        TextButton(onClick = { scope.launch { timer.claimRinger(session.id) } }) {
            Text(stringResource(Res.string.timer_ring_here))
        }
    }
}
