package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.calendar.CalendarStatus
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_connect
import it.matteopinna.myroutines.sync.resources.calendar_connected_as
import it.matteopinna.myroutines.sync.resources.calendar_connecting
import it.matteopinna.myroutines.sync.resources.calendar_disconnect
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_pending
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_text
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_title
import it.matteopinna.myroutines.sync.resources.calendar_hint
import it.matteopinna.myroutines.sync.resources.calendar_not_configured
import it.matteopinna.myroutines.sync.resources.sync_cancel
import org.jetbrains.compose.resources.stringResource

/** The connection to Google Calendar on this device, with its state. */
@Composable
internal fun CalendarAccountCard(
    status: CalendarStatus,
    pending: Long,
    blocked: Long,
    connecting: Boolean,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
) {
    SectionCard {
        val email = status.email
        when {
            !status.available -> {
                Hint(stringResource(Res.string.calendar_not_configured))
            }

            email == null -> {
                Hint(stringResource(Res.string.calendar_hint))
                Button(onClick = onConnect, enabled = !connecting) {
                    Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            if (connecting) Res.string.calendar_connecting else Res.string.calendar_connect,
                        ),
                    )
                }
            }

            else -> {
                Text(
                    stringResource(Res.string.calendar_connected_as, email),
                    style = MaterialTheme.typography.bodyLarge,
                )
                StatusLines(status, pending, blocked)
                if (status.problem == SyncProblem.SIGNED_OUT) {
                    Button(onClick = onConnect, enabled = !connecting) {
                        Text(stringResource(Res.string.calendar_connect))
                    }
                }
                Actions(
                    running = status.running,
                    onRefresh = onRefresh,
                    onDisconnect = onDisconnect,
                )
            }
        }
    }
}

@Composable
internal fun DisconnectCalendarDialog(
    pending: Long,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.calendar_disconnect_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.calendar_disconnect_text))
                if (pending > 0) Text(stringResource(Res.string.calendar_disconnect_pending, pending.toInt()))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.calendar_disconnect)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_cancel)) }
        },
    )
}
