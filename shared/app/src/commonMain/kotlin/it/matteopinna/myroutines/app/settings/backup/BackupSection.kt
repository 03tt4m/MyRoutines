package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_csv
import it.matteopinna.myroutines.app.resources.backup_title
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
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
        SettingsHeading(stringResource(Res.string.backup_title))
        BackupMainCard(
            stored = state.stored,
            busy = state.busy,
            onSaveBackup = { viewModel.saveBackup(transfer) },
            onSaveInApp = viewModel::saveInApp,
            onChooseFile = { viewModel.chooseFile(transfer) },
            onChooseStored = viewModel::chooseStored,
        )
        DriveBackupSection(onRestore = viewModel::restoreFrom)
        LedgerExchangeSection()

        SettingsHeading(stringResource(Res.string.backup_csv))
        BackupCsvCard(
            tables = state.tables,
            selectedTables = state.selectedTables,
            busy = state.busy,
            onToggleAllTables = viewModel::toggleAllTables,
            onToggleTable = viewModel::toggleTable,
            onExport = { viewModel.export(transfer, it) },
        )
    }

    state.preview?.let { preview ->
        BackupRestorePreviewDialog(
            preview = preview,
            onDismiss = viewModel::dismiss,
            onConfirmRestore = viewModel::confirmRestore,
            onRecover = viewModel::confirmSelective,
        )
    }

    state.rejection?.let { reason ->
        BackupRejectionDialog(
            reason = reason,
            onDismiss = viewModel::dismiss,
        )
    }
}
