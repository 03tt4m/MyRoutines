package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.database.ChecklistProgress
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_edit
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_progress
import it.matteopinna.myroutines.feature.tasks.resources.checklist_run
import org.jetbrains.compose.resources.stringResource

/** A checklist open for use: its items to tick, reorder and extend; "Modifica" opens the form for its details. */
@Composable
internal fun StandaloneChecklistDetailScreen(
    viewModel: StandaloneChecklistViewModel,
    checklist: StandaloneChecklist,
    progress: ChecklistProgress?,
    onEdit: () -> Unit,
    onRun: () -> Unit,
    onBack: () -> Unit,
    showBack: Boolean,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // The same flow across recompositions: a new one each time starts again from empty and flickers.
    val items by remember(checklist.id) { viewModel.observeItems(checklist.id) }
        .collectAsStateWithLifecycle(lifecycle = lifecycle, initialValue = emptyList())
    var confirmDeleteItemId by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (showBack) ChecklistTopBar(checklist.title, onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (!showBack) Text(checklist.title, style = MaterialTheme.typography.titleLarge)
                val subtitle =
                    listOfNotNull(
                        ChecklistContext.fromStored(checklist.context)?.let { stringResource(it.label) },
                        stringResource(Res.string.checklist_progress, progress?.done ?: 0, progress?.total ?: 0),
                    )
                Text(
                    subtitle.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Button(onClick = onRun) { Text(stringResource(Res.string.checklist_run)) }
                OutlinedButton(onClick = onEdit) { Text(stringResource(Res.string.checklist_edit)) }
            }
        }
        if (checklist.notes.isNotBlank()) {
            Text(checklist.notes, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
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
