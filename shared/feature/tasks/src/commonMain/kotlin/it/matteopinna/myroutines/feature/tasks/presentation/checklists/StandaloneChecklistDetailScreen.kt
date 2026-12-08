package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_title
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
    var confirmDeleteItemId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChecklistTopBar(checklist.title, onBack)

        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            ChecklistEditor(
                entries =
                    items.map {
                        ChecklistEntry(ChecklistPlace(it.id, it.parentId, it.section), it.title, it.done)
                    },
                events = viewModel.events(checklist.id) { confirmDeleteItemId = it },
            )
        }
    }

    confirmDeleteItemId?.let { id ->
        ConfirmChecklistDelete(
            title = Res.string.checklist_item_delete_title,
            text = Res.string.checklist_item_delete_text,
            onDismiss = { confirmDeleteItemId = null },
        ) {
            viewModel.deleteItem(id)
            confirmDeleteItemId = null
        }
    }
}
