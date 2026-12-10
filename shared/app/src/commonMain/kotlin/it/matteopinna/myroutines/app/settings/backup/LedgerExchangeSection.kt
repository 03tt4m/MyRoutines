package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.ledger_apply
import it.matteopinna.myroutines.app.resources.ledger_close
import it.matteopinna.myroutines.app.resources.ledger_exchange
import it.matteopinna.myroutines.app.resources.ledger_exchange_hint
import it.matteopinna.myroutines.app.resources.ledger_export_csv
import it.matteopinna.myroutines.app.resources.ledger_export_json
import it.matteopinna.myroutines.app.resources.ledger_import
import it.matteopinna.myroutines.app.resources.ledger_preview_duplicates
import it.matteopinna.myroutines.app.resources.ledger_preview_new
import it.matteopinna.myroutines.app.resources.ledger_preview_rejected
import it.matteopinna.myroutines.app.resources.ledger_preview_title
import it.matteopinna.myroutines.app.resources.ledger_problem_details
import it.matteopinna.myroutines.app.resources.ledger_problem_duration
import it.matteopinna.myroutines.app.resources.ledger_problem_order
import it.matteopinna.myroutines.app.resources.ledger_problem_outcome
import it.matteopinna.myroutines.app.resources.ledger_problem_time
import it.matteopinna.myroutines.app.resources.ledger_problem_title
import it.matteopinna.myroutines.app.resources.ledger_problem_unreadable
import it.matteopinna.myroutines.app.resources.ledger_row
import it.matteopinna.myroutines.database.export.ExchangeFormat
import it.matteopinna.myroutines.database.export.ImportPreview
import it.matteopinna.myroutines.database.export.ImportProblem
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Rejected rows listed in the preview; the count says how many there are in all. */
private const val SHOWN_ROWS = 20

/** Export and import of the Activity Ledger (ADR 0020). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LedgerExchangeSection() {
    val viewModel = koinViewModel<LedgerExchangeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val transfer = LocalFileTransfer.current
    ShowMessages(viewModel.messages)
    SettingsHeading(stringResource(Res.string.ledger_exchange))
    SectionCard {
        Hint(stringResource(Res.string.ledger_exchange_hint))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { viewModel.chooseFile(transfer) }, enabled = !state.busy) {
                Text(stringResource(Res.string.ledger_import))
            }
            OutlinedButton(onClick = { viewModel.export(ExchangeFormat.CSV, transfer) }, enabled = !state.busy) {
                Text(stringResource(Res.string.ledger_export_csv))
            }
            OutlinedButton(onClick = { viewModel.export(ExchangeFormat.JSON, transfer) }, enabled = !state.busy) {
                Text(stringResource(Res.string.ledger_export_json))
            }
        }
    }
    state.preview?.let {
        ImportDialog(it, onMap = viewModel::map, onDismiss = viewModel::cancel, onApply = viewModel::apply)
    }
}

@Composable
private fun ImportDialog(
    preview: ImportPreview,
    onMap: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.ledger_preview_title)) },
        text = { PreviewText(preview, onMap) },
        confirmButton = {
            TextButton(onClick = onApply, enabled = preview.toCreate.isNotEmpty()) {
                Text(stringResource(Res.string.ledger_apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ledger_close)) } },
    )
}

@Composable
private fun PreviewText(preview: ImportPreview, onMap: (String, String) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        ColumnChoices(preview, onMap)
        Text(stringResource(Res.string.ledger_preview_new, preview.toCreate.size))
        Text(stringResource(Res.string.ledger_preview_duplicates, preview.duplicates))
        Text(stringResource(Res.string.ledger_preview_rejected, preview.rejected.size))
        preview.rejected.take(SHOWN_ROWS).forEach {
            Hint(stringResource(Res.string.ledger_row, it.line, problemText(it.reason)))
        }
    }
}

@Composable
private fun problemText(problem: ImportProblem): String =
    stringResource(
        when (problem) {
            ImportProblem.UNREADABLE -> Res.string.ledger_problem_unreadable
            ImportProblem.NO_TITLE -> Res.string.ledger_problem_title
            ImportProblem.BAD_TIME -> Res.string.ledger_problem_time
            ImportProblem.END_NOT_AFTER_START -> Res.string.ledger_problem_order
            ImportProblem.BAD_DURATION -> Res.string.ledger_problem_duration
            ImportProblem.BAD_OUTCOME -> Res.string.ledger_problem_outcome
            ImportProblem.BAD_DETAILS -> Res.string.ledger_problem_details
        },
    )
