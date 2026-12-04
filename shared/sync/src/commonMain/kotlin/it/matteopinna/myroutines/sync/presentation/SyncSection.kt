package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.sync.ConflictReason
import it.matteopinna.myroutines.database.sync.ConflictSide
import it.matteopinna.myroutines.database.sync.SyncConflict
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import it.matteopinna.myroutines.sync.presentation.CalendarAccountViewModel
import it.matteopinna.myroutines.sync.presentation.rememberCalendarConsent
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_all_sent
import it.matteopinna.myroutines.sync.resources.sync_cancel
import it.matteopinna.myroutines.sync.resources.sync_conflict_constraint
import it.matteopinna.myroutines.sync.resources.sync_conflict_local
import it.matteopinna.myroutines.sync.resources.sync_conflict_parent
import it.matteopinna.myroutines.sync.resources.sync_conflict_remote
import it.matteopinna.myroutines.sync.resources.sync_conflicts_hint
import it.matteopinna.myroutines.sync.resources.sync_conflicts_title
import it.matteopinna.myroutines.sync.resources.sync_device_remove
import it.matteopinna.myroutines.sync.resources.sync_device_remove_text
import it.matteopinna.myroutines.sync.resources.sync_device_remove_title
import it.matteopinna.myroutines.sync.resources.sync_device_seen
import it.matteopinna.myroutines.sync.resources.sync_device_short_id
import it.matteopinna.myroutines.sync.resources.sync_devices
import it.matteopinna.myroutines.sync.resources.sync_devices_error
import it.matteopinna.myroutines.sync.resources.sync_devices_show
import it.matteopinna.myroutines.sync.resources.sync_dismiss
import it.matteopinna.myroutines.sync.resources.sync_dismiss_all
import it.matteopinna.myroutines.sync.resources.sync_last
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_no
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_text
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_title
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_yes
import it.matteopinna.myroutines.sync.resources.sync_never
import it.matteopinna.myroutines.sync.resources.sync_not_configured
import it.matteopinna.myroutines.sync.resources.sync_now
import it.matteopinna.myroutines.sync.resources.sync_pending
import it.matteopinna.myroutines.sync.resources.sync_problem_local
import it.matteopinna.myroutines.sync.resources.sync_problem_offline
import it.matteopinna.myroutines.sync.resources.sync_problem_quota
import it.matteopinna.myroutines.sync.resources.sync_problem_server
import it.matteopinna.myroutines.sync.resources.sync_restore
import it.matteopinna.myroutines.sync.resources.sync_running
import it.matteopinna.myroutines.sync.resources.sync_session_expired
import it.matteopinna.myroutines.sync.resources.sync_sign_in
import it.matteopinna.myroutines.sync.resources.sync_sign_out
import it.matteopinna.myroutines.sync.resources.sync_sign_out_text
import it.matteopinna.myroutines.sync.resources.sync_sign_out_title
import it.matteopinna.myroutines.sync.resources.sync_signed_in_as
import it.matteopinna.myroutines.sync.resources.sync_signed_out_hint
import it.matteopinna.myroutines.sync.resources.sync_signing_in
import it.matteopinna.myroutines.sync.resources.sync_this_device
import it.matteopinna.myroutines.sync.resources.sync_title
import it.matteopinna.myroutines.sync.resources.sync_untitled
import it.matteopinna.myroutines.sync.resources.sync_wifi_only
import it.matteopinna.myroutines.sync.resources.sync_wifi_only_hint
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/**
 * Settings, "Account e sincronizzazione": sign-in, sync state, versions set aside, devices.
 * [tableLabel] names a table in spoken Italian (the app owns those labels).
 */
@Composable
fun SyncSection(tableLabel: (String) -> String, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<SyncViewModel>()
    val calendarViewModel = koinViewModel<CalendarAccountViewModel>()
    val config = koinInject<SyncConfig>()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val signingIn by viewModel.signingIn.collectAsStateWithLifecycle()
    val justSignedIn by viewModel.justSignedIn.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val removingDeviceId by viewModel.removingDeviceId.collectAsStateWithLifecycle()
    val wifiOnly by viewModel.wifiOnly.collectAsStateWithLifecycle()
    val google = rememberGoogleSignIn(config)
    val consent = rememberCalendarConsent()
    ShowMessages(viewModel.messages.messages)
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var deviceToRemove by remember { mutableStateOf<CloudDevice?>(null) }
    var linkCalendar by rememberSaveable { mutableStateOf(false) }
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.sync_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card {
            val account = status.account
            when {
                !status.configured -> {
                    Hint(stringResource(Res.string.sync_not_configured))
                }

                account == null -> {
                    if (status.problem == SyncProblem.SIGNED_OUT) {
                        Problem(stringResource(Res.string.sync_session_expired))
                    } else {
                        Hint(stringResource(Res.string.sync_signed_out_hint))
                    }
                    Button(onClick = { viewModel.signIn(google) }, enabled = !signingIn) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (signingIn) Res.string.sync_signing_in else Res.string.sync_sign_in))
                    }
                }

                else -> {
                    Text(
                        stringResource(Res.string.sync_signed_in_as, account.email),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    StatusLines(status, pending)
                    ActionRow(
                        running = status.running,
                        onSync = viewModel::syncNow,
                        onSignOut = { confirmSignOut = true },
                    )
                }
            }
            if (AppTheme.platformStyle == PlatformStyle.MOBILE) {
                WifiOnlyRow(checked = wifiOnly, onChange = viewModel::setWifiOnly)
            }
        }

        if (conflicts.isNotEmpty()) {
            Text(
                stringResource(Res.string.sync_conflicts_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Card {
                Hint(stringResource(Res.string.sync_conflicts_hint))
                conflicts.forEach { conflict ->
                    ConflictRow(
                        conflict = conflict,
                        tableLabel = tableLabel(conflict.table),
                        onRestore = { viewModel.restore(conflict) },
                        onDismiss = { viewModel.dismiss(conflict) },
                    )
                }
                if (conflicts.size > 1) {
                    TextButton(onClick = viewModel::dismissAll) { Text(stringResource(Res.string.sync_dismiss_all)) }
                }
            }
        }

        if (status.account != null) {
            Text(
                stringResource(Res.string.sync_devices),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Card {
                DeviceList(
                    devices,
                    viewModel.deviceId,
                    removingDeviceId,
                    viewModel::loadDevices,
                    { deviceToRemove = it },
                )
            }
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(stringResource(Res.string.sync_sign_out_title)) },
            text = { Text(stringResource(Res.string.sync_sign_out_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    viewModel.signOut()
                }) { Text(stringResource(Res.string.sync_sign_out)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmSignOut = false },
                ) { Text(stringResource(Res.string.sync_cancel)) }
            },
        )
    }

    if (justSignedIn && !linkCalendar) {
        AlertDialog(
            onDismissRequest = {
                linkCalendar = true
                viewModel.calendarLinkHandled()
            },
            title = { Text(stringResource(Res.string.sync_link_calendar_title)) },
            text = { Text(stringResource(Res.string.sync_link_calendar_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        linkCalendar = true
                        viewModel.calendarLinkHandled()
                        calendarViewModel.connect(consent)
                    },
                ) { Text(stringResource(Res.string.sync_link_calendar_yes)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        linkCalendar = true
                        viewModel.calendarLinkHandled()
                    },
                ) { Text(stringResource(Res.string.sync_link_calendar_no)) }
            },
        )
    }

    deviceToRemove?.let { device ->
        AlertDialog(
            onDismissRequest = { if (removingDeviceId == null) deviceToRemove = null },
            title = { Text(stringResource(Res.string.sync_device_remove_title, device.name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    Text(stringResource(Res.string.sync_device_remove_text))
                    Hint(stringResource(Res.string.sync_device_short_id, device.id.takeLast(6)))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = removingDeviceId == null,
                    onClick = {
                        viewModel.removeDevice(device)
                        deviceToRemove = null
                    },
                ) { Text(stringResource(Res.string.sync_device_remove)) }
            },
            dismissButton = {
                TextButton(
                    enabled = removingDeviceId == null,
                    onClick = { deviceToRemove = null },
                ) { Text(stringResource(Res.string.sync_cancel)) }
            },
        )
    }
}

@Composable
private fun StatusLines(status: SyncStatus, pending: Long) {
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val last = status.lastSuccessAt
        Hint(
            when {
                status.running -> stringResource(Res.string.sync_running)
                last == null -> stringResource(Res.string.sync_never)
                else -> stringResource(Res.string.sync_last, dateTime(last))
            },
        )
        Hint(
            if (pending >
                0
            ) {
                stringResource(Res.string.sync_pending, pending.toInt())
            } else {
                stringResource(Res.string.sync_all_sent)
            },
        )
        when (status.problem) {
            SyncProblem.OFFLINE -> {
                Problem(stringResource(Res.string.sync_problem_offline))
            }

            SyncProblem.QUOTA -> {
                Problem(
                    stringResource(Res.string.sync_problem_quota, status.pausedUntil?.let { dateTime(it) }.orEmpty()),
                )
            }

            SyncProblem.SERVER -> {
                Problem(stringResource(Res.string.sync_problem_server))
            }

            SyncProblem.LOCAL -> {
                Problem(stringResource(Res.string.sync_problem_local))
            }

            SyncProblem.SIGNED_OUT, null -> {
                Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionRow(running: Boolean, onSync: () -> Unit, onSignOut: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Button(onClick = onSync, enabled = !running) {
            if (running) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.sync_now))
        }
        OutlinedButton(onClick = onSignOut) {
            Icon(Icons.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.sync_sign_out))
        }
    }
}

@Composable
private fun WifiOnlyRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.sync_wifi_only), style = MaterialTheme.typography.bodyLarge)
            Hint(stringResource(Res.string.sync_wifi_only_hint))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ConflictRow(conflict: SyncConflict, tableLabel: String, onRestore: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(conflict.title ?: stringResource(Res.string.sync_untitled), style = MaterialTheme.typography.bodyLarge)
        val origin =
            when (conflict.reason) {
                ConflictReason.CONSTRAINT -> {
                    stringResource(Res.string.sync_conflict_constraint)
                }

                ConflictReason.MISSING_PARENT -> {
                    stringResource(Res.string.sync_conflict_parent)
                }

                ConflictReason.CONCURRENT_EDIT -> {
                    stringResource(
                        if (conflict.loser ==
                            ConflictSide.LOCAL
                        ) {
                            Res.string.sync_conflict_local
                        } else {
                            Res.string.sync_conflict_remote
                        },
                    )
                }
            }
        Hint("$tableLabel · $origin · ${dateTime(conflict.createdAt)}")
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            if (conflict.reason == ConflictReason.CONCURRENT_EDIT) {
                TextButton(onClick = onRestore) { Text(stringResource(Res.string.sync_restore)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_dismiss)) }
        }
    }
}

@Composable
private fun DeviceList(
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
                                Text(stringResource(Res.string.sync_device_remove))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Card(content: @Composable () -> Unit) {
    val spacing = AppTheme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) { content() }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
