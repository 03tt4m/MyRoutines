package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_cancel
import it.matteopinna.myroutines.sync.resources.sync_device_revoke
import it.matteopinna.myroutines.sync.resources.sync_device_revoke_text
import it.matteopinna.myroutines.sync.resources.sync_device_revoke_title
import it.matteopinna.myroutines.sync.resources.sync_device_short_id
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_no
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_text
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_title
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_yes
import it.matteopinna.myroutines.sync.resources.sync_sign_out
import it.matteopinna.myroutines.sync.resources.sync_sign_out_text
import it.matteopinna.myroutines.sync.resources.sync_sign_out_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SignOutDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.sync_sign_out_title)) },
        text = { Text(stringResource(Res.string.sync_sign_out_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.sync_sign_out)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_cancel)) }
        },
    )
}

/** Offered right after sign-in: connect Google Calendar too. */
@Composable
internal fun LinkCalendarDialog(
    onDecline: () -> Unit,
    onAccept: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(Res.string.sync_link_calendar_title)) },
        text = { Text(stringResource(Res.string.sync_link_calendar_text)) },
        confirmButton = { TextButton(onClick = onAccept) { Text(stringResource(Res.string.sync_link_calendar_yes)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(Res.string.sync_link_calendar_no)) } },
    )
}

@Composable
internal fun RemoveDeviceDialog(
    device: CloudDevice,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(Res.string.sync_device_revoke_title, device.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.sync_device_revoke_text))
                Hint(stringResource(Res.string.sync_device_short_id, device.id.takeLast(6)))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = onConfirm,
            ) { Text(stringResource(Res.string.sync_device_revoke)) }
        },
        dismissButton = {
            TextButton(
                enabled = !busy,
                onClick = onDismiss,
            ) { Text(stringResource(Res.string.sync_cancel)) }
        },
    )
}
