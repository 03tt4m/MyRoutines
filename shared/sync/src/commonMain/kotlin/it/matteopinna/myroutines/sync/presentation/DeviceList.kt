package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_device_revoke
import it.matteopinna.myroutines.sync.resources.sync_device_seen
import it.matteopinna.myroutines.sync.resources.sync_device_short_id
import it.matteopinna.myroutines.sync.resources.sync_devices_error
import it.matteopinna.myroutines.sync.resources.sync_devices_show
import it.matteopinna.myroutines.sync.resources.sync_this_device
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Instant

@Composable
internal fun DeviceList(
    state: DevicesState,
    thisDevice: String,
    removingDeviceId: String?,
    onLoad: () -> Unit,
    onRemove: (CloudDevice) -> Unit,
) {
    when (state) {
        DevicesState.Hidden -> {
            TextButton(onClick = onLoad) { Text(stringResource(Res.string.sync_devices_show)) }
        }

        DevicesState.Loading -> {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }

        DevicesState.Failed -> {
            Problem(stringResource(Res.string.sync_devices_error))
            TextButton(onClick = onLoad) { Text(stringResource(Res.string.sync_devices_show)) }
        }

        is DevicesState.Loaded -> {
            state.devices.forEach { device ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        val suffix =
                            if (device.id ==
                                thisDevice
                            ) {
                                " (" + stringResource(Res.string.sync_this_device) + ")"
                            } else {
                                ""
                            }
                        Text(device.name + suffix, style = MaterialTheme.typography.bodyLarge)
                        val seen = device.lastSyncAt?.let { stringResource(Res.string.sync_device_seen, dateTime(it)) }
                        Hint(listOfNotNull(device.platform.ifBlank { null }, seen).joinToString(" · "))
                        if (state.devices.count { it.name == device.name } > 1) {
                            Hint(stringResource(Res.string.sync_device_short_id, device.id.takeLast(6)))
                        }
                    }
                    if (device.id != thisDevice) {
                        TextButton(
                            enabled = removingDeviceId == null,
                            onClick = { onRemove(device) },
                        ) {
                            if (removingDeviceId == device.id) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(Res.string.sync_device_revoke))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Problem(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

/** "27/11 10:42" in local time: short enough for a status line. */
@Composable
internal fun dateTime(epochMillis: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(koinInject<ZoneProvider>().current())

    fun two(value: Int) = value.toString().padStart(2, '0')
    return "${two(local.day)}/${two(local.month.ordinal + 1)} ${two(local.hour)}:${two(local.minute)}"
}
