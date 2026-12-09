package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.action_edit
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** What has been filled in, read only: label above value. Blank values are left out. */
@Composable
fun SummaryCard(rows: List<Pair<String, String?>>) {
    val filled = rows.filter { !it.second.isNullOrBlank() }
    if (filled.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(AppTheme.spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            filled.forEach { (label, value) ->
                Column {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(value.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** "Modifica", on the page that shows something. */
@Composable
fun EditButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Rounded.Edit, contentDescription = null)
        Text(stringResource(Res.string.action_edit))
    }
}
