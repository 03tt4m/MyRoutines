package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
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
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add
import it.matteopinna.myroutines.feature.tasks.resources.checklist_back
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_name
import it.matteopinna.myroutines.feature.tasks.resources.checklist_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StandaloneChecklistScreen(
    viewModel: StandaloneChecklistViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lists: List<StandaloneChecklist> by viewModel.checklists.collectAsStateWithLifecycle(
        lifecycle = lifecycle,
        initialValue = emptyList(),
    )
    var newTitle by remember { mutableStateOf("") }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    var selectedChecklistId by remember { mutableStateOf<String?>(null) }

    if (selectedChecklistId == null) {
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
                    text = stringResource(Res.string.checklist_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
            }

            // Without a weight a long list would push the field below off the screen.
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            ) {
                items(
                    items = lists,
                    key = { it.id },
                ) { checklist: StandaloneChecklist ->
                    ListItem(
                        headlineContent = { Text(checklist.title) },
                        leadingContent = { Icon(Icons.Rounded.Done, contentDescription = null) },
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = { confirmDeleteId = checklist.id }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = stringResource(Res.string.checklist_delete),
                                    )
                                }
                            }
                        },
                        colors =
                            ListItemDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        modifier = Modifier.fillMaxWidth().clickable { selectedChecklistId = checklist.id },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text(stringResource(Res.string.checklist_name)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Button(onClick = {
                    if (newTitle.isNotBlank()) {
                        viewModel.saveChecklist(newTitle)
                        newTitle = ""
                    }
                }) {
                    Text(stringResource(Res.string.checklist_add))
                }
            }
        }

        confirmDeleteId?.let { id ->
            AlertDialog(
                onDismissRequest = { confirmDeleteId = null },
                title = { Text(stringResource(Res.string.checklist_delete_title)) },
                text = { Text(stringResource(Res.string.checklist_delete_text)) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteChecklist(id)
                        confirmDeleteId = null
                    }) {
                        Text(stringResource(Res.string.checklist_delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteId = null }) {
                        Text(stringResource(Res.string.cancel))
                    }
                },
            )
        }
    } else {
        val checklist = lists.firstOrNull { it.id == selectedChecklistId }
        checklist?.let {
            StandaloneChecklistDetailScreen(
                checklist = it,
                onBack = { selectedChecklistId = null },
            )
        }
    }
}
