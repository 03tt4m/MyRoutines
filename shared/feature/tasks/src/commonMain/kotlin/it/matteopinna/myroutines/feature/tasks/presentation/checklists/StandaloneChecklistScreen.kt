package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_name
import it.matteopinna.myroutines.feature.tasks.resources.checklist_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StandaloneChecklistScreen(
    viewModel: StandaloneChecklistViewModel = koinViewModel(),
    onBack: () -> Unit,
    openId: String? = null,
    onOpened: () -> Unit = {},
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lists: List<StandaloneChecklist> by viewModel.checklists.collectAsStateWithLifecycle(
        lifecycle = lifecycle,
        initialValue = emptyList(),
    )
    var newTitle by remember { mutableStateOf("") }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    var selectedChecklistId by remember { mutableStateOf<String?>(null) }

    // A link from elsewhere opens its checklist once.
    LaunchedEffect(openId) {
        if (openId != null) {
            selectedChecklistId = openId
            onOpened()
        }
    }

    // A checklist that is not there (not loaded yet, or deleted) leaves the list on screen.
    val selected = lists.firstOrNull { it.id == selectedChecklistId }
    if (selected == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChecklistTopBar(stringResource(Res.string.checklist_title), onBack)
            ChecklistList(lists, onOpen = { selectedChecklistId = it }, onDelete = { confirmDeleteId = it })
            NewEntryRow(
                value = newTitle,
                placeholder = Res.string.checklist_name,
                onValueChange = { newTitle = it },
                onAdd = viewModel::saveChecklist,
            )
        }

        confirmDeleteId?.let { id ->
            ConfirmChecklistDelete(
                title = Res.string.checklist_delete_title,
                text = Res.string.checklist_delete_text,
                onDismiss = { confirmDeleteId = null },
            ) {
                viewModel.deleteChecklist(id)
                confirmDeleteId = null
            }
        }
    } else {
        BackHandler { selectedChecklistId = null }
        StandaloneChecklistDetailScreen(
            checklist = selected,
            onBack = { selectedChecklistId = null },
        )
    }
}

@Composable
private fun ColumnScope.ChecklistList(
    lists: List<StandaloneChecklist>,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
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
                        TextButton(onClick = { onDelete(checklist.id) }) {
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
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = 48.dp,
                        ).clickable(role = Role.Button) { onOpen(checklist.id) },
            )
        }
    }
}
