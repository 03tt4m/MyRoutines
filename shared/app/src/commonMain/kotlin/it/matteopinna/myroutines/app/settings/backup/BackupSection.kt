package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_auto_hint
import it.matteopinna.myroutines.app.resources.backup_choose_file
import it.matteopinna.myroutines.app.resources.backup_csv
import it.matteopinna.myroutines.app.resources.backup_csv_all
import it.matteopinna.myroutines.app.resources.backup_csv_export
import it.matteopinna.myroutines.app.resources.backup_csv_hint
import it.matteopinna.myroutines.app.resources.backup_in_app
import it.matteopinna.myroutines.app.resources.backup_kind_automatic
import it.matteopinna.myroutines.app.resources.backup_kind_manual
import it.matteopinna.myroutines.app.resources.backup_kind_pre_migration
import it.matteopinna.myroutines.app.resources.backup_kind_pre_restore
import it.matteopinna.myroutines.app.resources.backup_reject_damaged
import it.matteopinna.myroutines.app.resources.backup_reject_inconsistent
import it.matteopinna.myroutines.app.resources.backup_reject_newer
import it.matteopinna.myroutines.app.resources.backup_reject_not_a_backup
import it.matteopinna.myroutines.app.resources.backup_reject_title
import it.matteopinna.myroutines.app.resources.backup_restore
import it.matteopinna.myroutines.app.resources.backup_restore_confirm
import it.matteopinna.myroutines.app.resources.backup_restore_from_app
import it.matteopinna.myroutines.app.resources.backup_restore_other_device
import it.matteopinna.myroutines.app.resources.backup_restore_safety
import it.matteopinna.myroutines.app.resources.backup_restore_title
import it.matteopinna.myroutines.app.resources.backup_restore_totals
import it.matteopinna.myroutines.app.resources.backup_save_file
import it.matteopinna.myroutines.app.resources.backup_title
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.app.resources.ok
import it.matteopinna.myroutines.database.backup.BackupPreview
import it.matteopinna.myroutines.database.backup.BackupReason
import it.matteopinna.myroutines.database.backup.RejectReason
import it.matteopinna.myroutines.database.backup.StoredBackup
import it.matteopinna.myroutines.database.backup.TableCount
import it.matteopinna.myroutines.database.export.ExportableTable
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.presentation.DriveBackupSection
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Backup, restore and CSV export (spec §20), for the settings page. */
@Composable
internal fun BackupSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<BackupViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val transfer = LocalFileTransfer.current
    val spacing = AppTheme.spacing
    ShowMessages(viewModel.messages)

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        SectionHeader(stringResource(Res.string.backup_title))
        BackupMainCard(
            state = state,
            onSaveBackup = { viewModel.saveBackup(transfer) },
            onSaveInApp = viewModel::saveInApp,
            onChooseFile = { viewModel.chooseFile(transfer) },
            onChooseStored = viewModel::chooseStored,
            onRestoreFrom = viewModel::restoreFrom,
            busy = state.busy,
        )
        DriveBackupSection(onRestore = viewModel::restoreFrom)
        LedgerExchangeSection()

        SectionHeader(stringResource(Res.string.backup_csv))
        BackupCsvCard(
            state = state,
            onToggleAllTables = viewModel::toggleAllTables,
            onToggleTable = viewModel::toggleTable,
            onExportCsv = { viewModel.exportCsv(transfer) },
            busy = state.busy,
        )
    }

    state.preview?.let { preview ->
        BackupRestorePreviewDialog(
            preview = preview,
            onDismiss = viewModel::dismiss,
            onConfirmRestore = viewModel::confirmRestore,
        )
    }

    state.rejection?.let { reason ->
        BackupRejectionDialog(
            reason = reason,
            onDismiss = viewModel::dismiss,
        )
    }
}

@Composable
private fun BackupMainCard(
    state: BackupUiState,
    onSaveBackup: () -> Unit,
    onSaveInApp: () -> Unit,
    onChooseFile: () -> Unit,
    onChooseStored: (String) -> Unit,
    onRestoreFrom: (ByteArray) -> Unit,
    busy: Boolean,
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
        if (state.stored.isNotEmpty()) {
            Text(stringResource(Res.string.backup_restore_from_app), style = MaterialTheme.typography.labelMedium)
            state.stored.forEach { backup ->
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

@Composable
private fun BackupCsvCard(
    state: BackupUiState,
    onToggleAllTables: () -> Unit,
    onToggleTable: (String) -> Unit,
    onExportCsv: () -> Unit,
    busy: Boolean,
) {
    SectionCard {
        Text(
            stringResource(Res.string.backup_csv_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onToggleAllTables) { Text(stringResource(Res.string.backup_csv_all)) }
        state.tables.forEach { table ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = table.name in state.selectedTables,
                    onCheckedChange = { onToggleTable(table.name) },
                )
                Text(TableLabels.of(table.name), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(
                    table.rows.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onExportCsv,
            enabled = state.selectedTables.isNotEmpty() && !busy,
        ) { Text(stringResource(Res.string.backup_csv_export)) }
    }
}

@Composable
private fun BackupRestorePreviewDialog(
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
                    Text("${tableCount.table}: ${tableCount.rows}", style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun BackupRejectionDialog(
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

@Composable
private fun kindLabel(reason: BackupReason): String =
    stringResource(
        when (reason) {
            BackupReason.MANUAL -> Res.string.backup_kind_manual
            BackupReason.AUTOMATIC -> Res.string.backup_kind_automatic
            BackupReason.PRE_MIGRATION -> Res.string.backup_kind_pre_migration
            BackupReason.PRE_RESTORE -> Res.string.backup_kind_pre_restore
        },
    )
