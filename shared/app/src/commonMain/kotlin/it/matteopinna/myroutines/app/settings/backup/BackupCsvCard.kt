package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_csv_all
import it.matteopinna.myroutines.app.resources.backup_csv_export
import it.matteopinna.myroutines.app.resources.backup_csv_hint
import it.matteopinna.myroutines.app.resources.backup_export_excel
import it.matteopinna.myroutines.app.resources.backup_export_ics
import it.matteopinna.myroutines.app.resources.backup_export_pdf
import it.matteopinna.myroutines.database.export.ExportFormat
import it.matteopinna.myroutines.database.export.ExportableTable
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Card for the selective export. */
@Composable
internal fun BackupCsvCard(
    tables: List<ExportableTable>,
    selectedTables: Set<String>,
    busy: Boolean,
    onToggleAllTables: () -> Unit,
    onToggleTable: (String) -> Unit,
    onExport: (ExportFormat) -> Unit,
) {
    SectionCard {
        Text(
            stringResource(Res.string.backup_csv_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onToggleAllTables) { Text(stringResource(Res.string.backup_csv_all)) }
        tables.forEach { table ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = table.name in selectedTables,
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
        ExportButtons(hasSelection = selectedTables.isNotEmpty(), busy = busy, onExport = onExport)
    }
}

@Composable
private fun ExportButtons(hasSelection: Boolean, busy: Boolean, onExport: (ExportFormat) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        listOf(
            ExportFormat.CSV to Res.string.backup_csv_export,
            ExportFormat.EXCEL to Res.string.backup_export_excel,
            ExportFormat.PDF to Res.string.backup_export_pdf,
        ).forEach { (format, label) ->
            Button(onClick = { onExport(format) }, enabled = hasSelection && !busy) { Text(stringResource(label)) }
        }
        // The calendar file does not depend on the selection above.
        OutlinedButton(onClick = { onExport(ExportFormat.ICS) }, enabled = !busy) {
            Text(stringResource(Res.string.backup_export_ics))
        }
    }
}
