package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_devices
import it.matteopinna.myroutines.sync.resources.copy_devices_hint
import it.matteopinna.myroutines.sync.resources.copy_hours
import it.matteopinna.myroutines.sync.resources.copy_off
import it.matteopinna.myroutines.sync.resources.copy_remove
import it.matteopinna.myroutines.sync.resources.copy_remove_text
import it.matteopinna.myroutines.sync.resources.copy_remove_title
import it.matteopinna.myroutines.sync.resources.copy_timeout
import it.matteopinna.myroutines.sync.resources.sync_cancel
import org.jetbrains.compose.resources.stringResource

private val TIMEOUTS = listOf(6, 12, 24, 48)

/** Off, or one of the writable calendars. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CopyDestinationChips(
    destinations: List<Google_calendar>,
    selected: String,
    onSelected: (String) -> Unit,
    noneLabel: String = stringResource(Res.string.copy_off),
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = selected.isBlank(),
            onClick = { onSelected("") },
            label = { Text(noneLabel) },
        )
        destinations.forEach { calendar ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == calendar.google_id,
                onClick = { onSelected(calendar.google_id) },
                label = { Text(calendar.title) },
            )
        }
    }
}

@Composable
internal fun CopySwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Which devices write the copies, in order of priority, and how long to wait for one before the next. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CopyDevicesCard(
    state: CopyState,
    onMove: (deviceId: String, up: Boolean) -> Unit,
    onTimeout: (Int) -> Unit,
) {
    Text(
        stringResource(Res.string.copy_devices),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SectionCard {
        Hint(stringResource(Res.string.copy_devices_hint))
        state.devices.forEachIndexed { index, device ->
            DeviceRow(
                device = device,
                first = index == 0,
                last = index == state.devices.lastIndex,
                timeoutHours = state.timeoutHours,
                onMove = { up -> onMove(device.id, up) },
            )
        }
        Text(stringResource(Res.string.copy_timeout), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            TIMEOUTS.forEach { hours ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = state.timeoutHours == hours,
                    onClick = { onTimeout(hours) },
                    label = { Text(stringResource(Res.string.copy_hours, hours)) },
                )
            }
        }
    }
}

@Composable
internal fun RemoveCopiesDialog(
    copies: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.copy_remove_title)) },
        text = { Text(stringResource(Res.string.copy_remove_text, copies)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.copy_remove)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_cancel)) } },
    )
}
