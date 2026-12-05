package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.presentation.CalendarAccountViewModel
import it.matteopinna.myroutines.sync.presentation.rememberCalendarConsent
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_devices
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
        SyncAccountCard(status, pending, signingIn, wifiOnly, viewModel, onSignIn = { viewModel.signIn(google) }) {
            confirmSignOut = true
        }

        if (conflicts.isNotEmpty()) SyncConflictsCard(conflicts, tableLabel, viewModel)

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
        SignOutDialog(onDismiss = { confirmSignOut = false }) {
            confirmSignOut = false
            viewModel.signOut()
        }
    }

    if (justSignedIn && !linkCalendar) {
        val handled = {
            linkCalendar = true
            viewModel.calendarLinkHandled()
        }
        LinkCalendarDialog(onDecline = handled) {
            handled()
            calendarViewModel.connect(consent)
        }
    }

    deviceToRemove?.let { device ->
        RemoveDeviceDialog(device, busy = removingDeviceId != null, onDismiss = { deviceToRemove = null }) {
            viewModel.removeDevice(device)
            deviceToRemove = null
        }
    }
}
