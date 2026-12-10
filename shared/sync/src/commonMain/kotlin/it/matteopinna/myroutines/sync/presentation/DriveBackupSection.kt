package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.drive.DriveFile
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.drive_automatic
import it.matteopinna.myroutines.sync.resources.drive_backup_row
import it.matteopinna.myroutines.sync.resources.drive_connect
import it.matteopinna.myroutines.sync.resources.drive_disconnect
import it.matteopinna.myroutines.sync.resources.drive_hint
import it.matteopinna.myroutines.sync.resources.drive_last_upload
import it.matteopinna.myroutines.sync.resources.drive_never
import it.matteopinna.myroutines.sync.resources.drive_no_backups
import it.matteopinna.myroutines.sync.resources.drive_other_device
import it.matteopinna.myroutines.sync.resources.drive_restore
import it.matteopinna.myroutines.sync.resources.drive_show_backups
import it.matteopinna.myroutines.sync.resources.drive_this_device
import it.matteopinna.myroutines.sync.resources.drive_title
import it.matteopinna.myroutines.sync.resources.drive_unavailable
import it.matteopinna.myroutines.sync.resources.drive_upload_now
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Backups on Google Drive (ADR 0015), shown inside Settings > Backup. [onRestore] gets a downloaded backup,
 * which goes through the same checks and confirmation as a file.
 */
@Composable
fun DriveBackupSection(onRestore: (ByteArray) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<DriveBackupViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val consent = rememberDriveConsent()
    ShowMessages(viewModel.messages.messages)
    val spacing = AppTheme.spacing

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        CardTitle(stringResource(Res.string.drive_title))
        Text(
            stringResource(Res.string.drive_hint, DriveBackups.KEEP),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val current = state ?: return@Column
        when {
            !viewModel.available -> {
                Text(stringResource(Res.string.drive_unavailable), style = MaterialTheme.typography.bodySmall)
            }

            !current.connected -> {
                OutlinedButton(onClick = { viewModel.connect(consent) }, enabled = !busy) {
                    Text(stringResource(Res.string.drive_connect))
                }
            }

            else -> {
                Text(
                    current.lastUpload?.let {
                        stringResource(Res.string.drive_last_upload, dateTime(it.toEpochMilliseconds()))
                    } ?: stringResource(Res.string.drive_never),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.drive_automatic), Modifier.weight(1f))
                    Switch(checked = current.automatic, onCheckedChange = viewModel::setAutomatic)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.item)) {
                    OutlinedButton(onClick = viewModel::uploadNow, enabled = !busy) {
                        Text(stringResource(Res.string.drive_upload_now))
                    }
                    TextButton(onClick = viewModel::disconnect, enabled = !busy) {
                        Text(stringResource(Res.string.drive_disconnect))
                    }
                }
                TextButton(onClick = viewModel::showFiles, enabled = !busy) {
                    Text(stringResource(Res.string.drive_show_backups))
                }
                files?.let { list ->
                    if (list.isEmpty()) {
                        Text(stringResource(Res.string.drive_no_backups), style = MaterialTheme.typography.bodySmall)
                    }
                    list.forEach { file ->
                        DriveFileRow(file, viewModel.isThisDevice(file), busy) { viewModel.restore(file, onRestore) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveFileRow(file: DriveFile, thisDevice: Boolean, busy: Boolean, onRestore: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(
                Res.string.drive_backup_row,
                dateTime(file.createdAt.toEpochMilliseconds()),
                stringResource(if (thisDevice) Res.string.drive_this_device else Res.string.drive_other_device),
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRestore, enabled = !busy) { Text(stringResource(Res.string.drive_restore)) }
    }
}
