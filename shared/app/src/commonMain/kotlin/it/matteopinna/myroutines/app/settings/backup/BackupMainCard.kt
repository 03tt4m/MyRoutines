package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_auto_hint
import it.matteopinna.myroutines.app.resources.backup_choose_file
import it.matteopinna.myroutines.app.resources.backup_in_app
import it.matteopinna.myroutines.app.resources.backup_restore
import it.matteopinna.myroutines.app.resources.backup_restore_from_app
import it.matteopinna.myroutines.app.resources.backup_save_file
import it.matteopinna.myroutines.database.backup.BackupReason
import it.matteopinna.myroutines.database.backup.StoredBackup
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Main card for JSON backup operations. */
@Composable
internal fun BackupMainCard(
    stored: List<StoredBackup>,
    busy: Boolean,
    onSaveBackup: () -> Unit,
    onSaveInApp: () -> Unit,
    onChooseFile: () -> Unit,
    onChooseStored: (String) -> Unit,
) {
    SectionCard {
        Text(
            stringResource(Res.string.backup_auto_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = onSaveBackup, enabled = !busy) {
                Text(stringResource(Res.string.backup_save_file))
            }
            OutlinedButton(onClick = onSaveInApp, enabled = !busy) {
                Text(stringResource(Res.string.backup_in_app))
            }
        }
        OutlinedButton(onClick = onChooseFile, enabled = !busy) {
            Text(stringResource(Res.string.backup_choose_file))
        }
        if (stored.isNotEmpty()) {
            Text(stringResource(Res.string.backup_restore_from_app), style = MaterialTheme.typography.labelMedium)
            stored.forEach { backup ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dateTimeLabel(backup.createdAt), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            kindLabel(backup.reason),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onChooseStored(backup.name) }, enabled = !busy) {
                        Text(stringResource(Res.string.backup_restore))
                    }
                }
            }
        }
    }
}
