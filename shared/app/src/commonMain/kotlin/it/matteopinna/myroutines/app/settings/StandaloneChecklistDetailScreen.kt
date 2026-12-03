package it.matteopinna.myroutines.app.settings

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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = checklist.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = items,
                key = { it.id },
            ) { item: StandaloneChecklistItem ->
                ListItem(
                    headlineContent = { Text(item.title) },
                    leadingContent = {
                        IconButton(
                            onClick = { viewModel.toggleItem(item.id, !item.done) },
                        ) {
                            Text(
                                if (item.done) "✔" else "○",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                    },
                    trailingContent = {
                        TextButton(onClick = { confirmDeleteItemId = item.id }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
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
                placeholder = { Text("Nuova voce") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                if (newItemTitle.isNotBlank()) {
                    viewModel.saveItem(checklist.id, newItemTitle)
                    newItemTitle =
                        ""
                }
            }) {
                Text("Aggiungi")
            }
        }
    }

    confirmDeleteItemId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteItemId = null },
            title = { Text("Elimina voce?") },
            text = { Text("La voce verrà rimossa dalla checklist.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteItem(id)
                    confirmDeleteItemId = null
                }) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteItemId = null }) {
                    Text("Annulla")
                }
            },
        )
    }
}
