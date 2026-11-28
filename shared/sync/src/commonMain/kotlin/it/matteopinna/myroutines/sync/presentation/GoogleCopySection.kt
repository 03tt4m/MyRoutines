package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_blocks
import it.matteopinna.myroutines.sync.resources.copy_cleaning
import it.matteopinna.myroutines.sync.resources.copy_count
import it.matteopinna.myroutines.sync.resources.copy_device_copying
import it.matteopinna.myroutines.sync.resources.copy_device_late
import it.matteopinna.myroutines.sync.resources.copy_device_not_ready
import it.matteopinna.myroutines.sync.resources.copy_device_spare
import it.matteopinna.myroutines.sync.resources.copy_device_this
import it.matteopinna.myroutines.sync.resources.copy_devices
import it.matteopinna.myroutines.sync.resources.copy_devices_hint
import it.matteopinna.myroutines.sync.resources.copy_down
import it.matteopinna.myroutines.sync.resources.copy_hint
import it.matteopinna.myroutines.sync.resources.copy_hours
import it.matteopinna.myroutines.sync.resources.copy_off
import it.matteopinna.myroutines.sync.resources.copy_remove
import it.matteopinna.myroutines.sync.resources.copy_remove_text
import it.matteopinna.myroutines.sync.resources.copy_remove_title
import it.matteopinna.myroutines.sync.resources.copy_routines
import it.matteopinna.myroutines.sync.resources.copy_timeout
import it.matteopinna.myroutines.sync.resources.copy_title
import it.matteopinna.myroutines.sync.resources.copy_up
import it.matteopinna.myroutines.sync.resources.sync_cancel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TIMEOUTS = listOf(6, 12, 24, 48)

/** "Copia su Google": where the internal events are copied and which device does it (ADR 0008, step 22e). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleCopySection(calendars: List<Google_calendar>) {
    val viewModel = koinViewModel<GoogleCopyViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    val destinations = calendars.filter { it.access_role == "owner" || it.access_role == "writer" }

    Text(
        stringResource(Res.string.copy_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Card {
        Hint(stringResource(Res.string.copy_hint))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.calendarId.isBlank(),
                onClick = { viewModel.setCalendar("") },
                label = { Text(stringResource(Res.string.copy_off)) },
            )
            destinations.forEach { calendar ->
                FilterChip(
                    selected = state.calendarId == calendar.google_id,
                    onClick = { viewModel.setCalendar(calendar.google_id) },
                    label = { Text(calendar.title) },
                )
            }
        }
        if (state.calendarId.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.copy_blocks),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = state.blocks, onCheckedChange = viewModel::setBlocks)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.copy_routines),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = state.routines, onCheckedChange = viewModel::setRoutines)
            }
        }
        if (state.copies > 0) Hint(stringResource(Res.string.copy_count, state.copies.toInt()))
        if (state.cleaning) Hint(stringResource(Res.string.copy_cleaning))
        if (state.copies > 0 && !state.cleaning) {
            TextButton(onClick = { confirmRemove = true }) { Text(stringResource(Res.string.copy_remove)) }
        }
    }

    if (state.calendarId.isNotBlank() && state.devices.isNotEmpty()) {
        Text(
            stringResource(Res.string.copy_devices),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card {
            Hint(stringResource(Res.string.copy_devices_hint))
            state.devices.forEachIndexed { index, device ->
                DeviceRow(
                    device = device,
                    first = index == 0,
                    last = index == state.devices.lastIndex,
                    timeoutHours = state.timeoutHours,
                    onMove = { up -> viewModel.move(device.id, up) },
                )
            }
            Text(stringResource(Res.string.copy_timeout), style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TIMEOUTS.forEach { hours ->
                    FilterChip(
                        selected = state.timeoutHours == hours,
                        onClick = { viewModel.setTimeout(hours) },
                        label = { Text(stringResource(Res.string.copy_hours, hours)) },
                    )
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(Res.string.copy_remove_title)) },
            text = { Text(stringResource(Res.string.copy_remove_text, state.copies.toInt())) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    viewModel.removeCopies()
                }) { Text(stringResource(Res.string.copy_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text(stringResource(Res.string.sync_cancel)) }
            },
        )
    }
}

@Composable
private fun DeviceRow(
    device: CopyDeviceRow,
    first: Boolean,
    last: Boolean,
    timeoutHours: Int,
    onMove: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val name = if (device.isThis) stringResource(Res.string.copy_device_this, device.name) else device.name
            Text(name, style = MaterialTheme.typography.bodyLarge)
            val role =
                when {
                    device.copying -> stringResource(Res.string.copy_device_copying)
                    !device.ready -> stringResource(Res.string.copy_device_not_ready)
                    device.late -> stringResource(Res.string.copy_device_late, timeoutHours, dateTime(device.seenAt))
                    else -> stringResource(Res.string.copy_device_spare)
                }
            Hint("${device.platform} · $role")
        }
        IconButton(onClick = { onMove(true) }, enabled = !first) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.copy_up, device.name))
        }
        IconButton(onClick = { onMove(false) }, enabled = !last) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.copy_down, device.name),
            )
        }
    }
}
