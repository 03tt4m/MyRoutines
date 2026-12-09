package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_reject_damaged
import it.matteopinna.myroutines.app.resources.backup_reject_inconsistent
import it.matteopinna.myroutines.app.resources.backup_reject_newer
import it.matteopinna.myroutines.app.resources.backup_reject_not_a_backup
import it.matteopinna.myroutines.app.resources.backup_reject_title
import it.matteopinna.myroutines.app.resources.ok
import it.matteopinna.myroutines.database.backup.RejectReason
import it.matteopinna.myroutines.designsystem.component.TextButton
import org.jetbrains.compose.resources.stringResource

/** Dialog for backup rejection reason. */
@Composable
internal fun BackupRejectionDialog(
    reason: RejectReason,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.backup_reject_title)) },
        text = {
            Text(
                stringResource(
                    when (reason) {
                        RejectReason.NOT_A_BACKUP -> Res.string.backup_reject_not_a_backup
                        RejectReason.DAMAGED -> Res.string.backup_reject_damaged
                        RejectReason.NEWER_APP -> Res.string.backup_reject_newer
                        RejectReason.INCONSISTENT -> Res.string.backup_reject_inconsistent
                    },
                ),
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ok)) } },
    )
}
