package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.more_actions
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_empty
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_search
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_title
import org.jetbrains.compose.resources.stringResource

/** A "more" button with one action, for actions used rarely (Salva come modello). */
@Composable
fun MoreMenu(
    label: String,
    onSelect: () -> Unit,
    extraItems: List<Pair<String, () -> Unit>> = emptyList(),
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.more_actions))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(label) }, onClick = {
                open = false
                onSelect()
            })
            extraItems.forEach { (itemLabel, action) ->
                DropdownMenuItem(text = { Text(itemLabel) }, onClick = {
                    open = false
                    action()
                })
            }
        }
    }
}

/** Searchable list of open top-level tasks to move this task under. */
@Composable
internal fun ParentPickerDialog(
    candidates: List<Task>,
    hint: String,
    onDismiss: () -> Unit,
    onPick: (Task) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = candidates.filter { it.title.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.task_move_under_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.task_move_under_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (shown.isEmpty()) {
                    Text(
                        stringResource(Res.string.task_move_under_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(shown, key = { it.id }) { task ->
                            Text(
                                task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) {
                                            onPick(task)
                                        }.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
