package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.ledger_column
import it.matteopinna.myroutines.app.resources.ledger_column_end
import it.matteopinna.myroutines.app.resources.ledger_column_none
import it.matteopinna.myroutines.app.resources.ledger_column_notes
import it.matteopinna.myroutines.app.resources.ledger_column_quantity
import it.matteopinna.myroutines.app.resources.ledger_column_start
import it.matteopinna.myroutines.app.resources.ledger_column_title
import it.matteopinna.myroutines.database.export.ImportPreview
import it.matteopinna.myroutines.designsystem.component.TextButton
import org.jetbrains.compose.resources.stringResource

/** The fields worth choosing by hand; the others are taken when the file uses their name. */
private val choosable =
    listOf(
        "title" to Res.string.ledger_column_title,
        "started_at" to Res.string.ledger_column_start,
        "ended_at" to Res.string.ledger_column_end,
        "notes" to Res.string.ledger_column_notes,
        "quantity" to Res.string.ledger_column_quantity,
    )

/** For a CSV file: which of its columns is each field. */
@Composable
internal fun ColumnChoices(preview: ImportPreview, onMap: (String, String) -> Unit) {
    if (preview.columns.isEmpty()) return
    choosable.forEach { (field, label) ->
        var open by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { open = true }) {
                val column = preview.mapping[field] ?: stringResource(Res.string.ledger_column_none)
                Text(stringResource(Res.string.ledger_column, stringResource(label), column))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                preview.columns.forEach { column ->
                    DropdownMenuItem(
                        text = { Text(column) },
                        onClick = {
                            open = false
                            onMap(field, column)
                        },
                    )
                }
            }
        }
    }
}
