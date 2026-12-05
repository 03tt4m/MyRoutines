package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.presentation.CalendarAccountViewModel
import it.matteopinna.myroutines.sync.presentation.rememberCalendarConsent
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_cancel
import it.matteopinna.myroutines.sync.resources.sync_conflicts_hint
import it.matteopinna.myroutines.sync.resources.sync_conflicts_title
import it.matteopinna.myroutines.sync.resources.sync_device_remove
import it.matteopinna.myroutines.sync.resources.sync_device_remove_text
import it.matteopinna.myroutines.sync.resources.sync_device_remove_title
import it.matteopinna.myroutines.sync.resources.sync_device_short_id
import it.matteopinna.myroutines.sync.resources.sync_devices
import it.matteopinna.myroutines.sync.resources.sync_dismiss_all
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_no
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_text
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_title
import it.matteopinna.myroutines.sync.resources.sync_link_calendar_yes
import it.matteopinna.myroutines.sync.resources.sync_not_configured
import it.matteopinna.myroutines.sync.resources.sync_session_expired
import it.matteopinna.myroutines.sync.resources.sync_sign_in
import it.matteopinna.myroutines.sync.resources.sync_sign_out
import it.matteopinna.myroutines.sync.resources.sync_sign_out_text
import it.matteopinna.myroutines.sync.resources.sync_sign_out_title
import it.matteopinna.myroutines.sync.resources.sync_signed_in_as
import it.matteopinna.myroutines.sync.resources.sync_signed_out_hint
import it.matteopinna.myroutines.sync.resources.sync_signing_in
import it.matteopinna.myroutines.sync.resources.sync_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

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
        SectionCard {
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
            SectionCard {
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
            SectionCard {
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
