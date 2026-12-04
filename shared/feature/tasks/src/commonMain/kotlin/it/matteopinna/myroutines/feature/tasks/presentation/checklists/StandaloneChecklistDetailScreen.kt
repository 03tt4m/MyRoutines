package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.StandaloneChecklistItem
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add
import it.matteopinna.myroutines.feature.tasks.resources.checklist_back
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_new
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StandaloneChecklistDetailScreen(
    viewModel: StandaloneChecklistViewModel = koinViewModel(),
    checklist: StandaloneChecklist,
    onBack: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val items by viewModel
        .observeItems(
            checklist.id,
        ).collectAsStateWithLifecycle(lifecycle = lifecycle, initialValue = emptyList())
    var newItemTitle by remember { mutableStateOf("") }
    var confirmDeleteItemId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.checklist_back),
                )
            }
            Text(
                text = checklist.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }

        // Without a weight a long list would push the field below off the screen.
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        ) {
            items(
                items = items,
                key = { it.id },
            ) { item: StandaloneChecklistItem ->
                ListItem(
                    headlineContent = { Text(item.title) },
                    leadingContent = {
                        Checkbox(checked = item.done, onCheckedChange = { viewModel.toggleItem(item.id, it) })
                    },
                    trailingContent = {
                        TextButton(onClick = { confirmDeleteItemId = item.id }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.checklist_delete))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable { },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newItemTitle,
                onValueChange = { newItemTitle = it },
                placeholder = { Text(stringResource(Res.string.checklist_item_new)) },
                singleLine = true,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Button(onClick = {
                if (newItemTitle.isNotBlank()) {
                    viewModel.saveItem(checklist.id, newItemTitle)
                    newItemTitle =
                        ""
                }
            }) {
                Text(stringResource(Res.string.checklist_add))
            }
        }
    }

    confirmDeleteItemId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteItemId = null },
            title = { Text(stringResource(Res.string.checklist_item_delete_title)) },
            text = { Text(stringResource(Res.string.checklist_item_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteItem(id)
                    confirmDeleteItemId = null
                }) {
                    Text(stringResource(Res.string.checklist_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteItemId = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}
