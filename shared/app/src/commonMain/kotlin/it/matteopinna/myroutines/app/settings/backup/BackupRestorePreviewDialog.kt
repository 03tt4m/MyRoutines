package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_restore_confirm
import it.matteopinna.myroutines.app.resources.backup_restore_other_device
import it.matteopinna.myroutines.app.resources.backup_restore_safety
import it.matteopinna.myroutines.app.resources.backup_restore_title
import it.matteopinna.myroutines.app.resources.backup_restore_totals
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.database.backup.BackupPreview
import it.matteopinna.myroutines.database.backup.TableCount
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Dialog for backup restore preview and confirmation. */
@Composable
internal fun BackupRestorePreviewDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.backup_restore_title, dateTimeLabel(preview.createdAt))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.backup_restore_totals, preview.totalRows, preview.tables.size))
                preview.tables.forEach { tableCount ->
                    Text(
                        "${TableLabels.of(tableCount.table)}: ${tableCount.rows}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (preview.fromOtherDevice) Text(stringResource(Res.string.backup_restore_other_device))
                Text(stringResource(Res.string.backup_restore_safety), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmRestore) { Text(stringResource(Res.string.backup_restore_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
