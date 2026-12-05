package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_csv_all
import it.matteopinna.myroutines.app.resources.backup_csv_export
import it.matteopinna.myroutines.app.resources.backup_csv_hint
import it.matteopinna.myroutines.database.export.ExportableTable
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Card for CSV export operations. */
@Composable
internal fun BackupCsvCard(
    tables: List<ExportableTable>,
    selectedTables: Set<String>,
    busy: Boolean,
    onToggleAllTables: () -> Unit,
    onToggleTable: (String) -> Unit,
    onExportCsv: () -> Unit,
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
        Button(
            onClick = onExportCsv,
            enabled = selectedTables.isNotEmpty() && !busy,
        ) { Text(stringResource(Res.string.backup_csv_export)) }
    }
}
