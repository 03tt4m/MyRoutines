package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.database.ChecklistProgress
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.StandaloneChecklistItem
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_progress
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_title
import org.jetbrains.compose.resources.stringResource

private val INDENT = 24.dp

/** The execution page in place of the list, while a checklist is being carried out. Back returns to it. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ChecklistRun(
    viewModel: StandaloneChecklistViewModel,
    checklist: StandaloneChecklist,
    progress: ChecklistProgress?,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    ChecklistRunPage(viewModel, checklist, progress, onBack)
}

/** A checklist being carried out: a page of its own with every entry to tick, and nothing to change. */
@Composable
private fun ChecklistRunPage(
    viewModel: StandaloneChecklistViewModel,
    checklist: StandaloneChecklist,
    progress: ChecklistProgress?,
    onBack: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // The same flow across recompositions: a new one each time starts again from empty and flickers.
    val items by remember(checklist.id) { viewModel.observeItems(checklist.id) }
        .collectAsStateWithLifecycle(lifecycle = lifecycle, initialValue = emptyList())
    var resetting by remember { mutableStateOf(false) }
    val events = viewModel.events(checklist.id) {}
    val spacing = AppTheme.spacing
    val done = progress?.done ?: 0
    val total = progress?.total ?: 0

    Column(
        Modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop),
        verticalArrangement = Arrangement.spacedBy(spacing.item),
    ) {
        ChecklistTopBar(checklist.title, onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.checklist_progress, done, total), Modifier.weight(1f))
            OutlinedButton(onClick = { resetting = true }, enabled = done > 0) {
                Text(stringResource(Res.string.checklist_reset))
            }
        }
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
        )
        RunEntries(items, events.onToggle)
    }

    if (resetting) {
        ChecklistConfirmDialog(
            title = stringResource(Res.string.checklist_reset_title),
            text = stringResource(Res.string.checklist_reset_text),
            onDismiss = { resetting = false },
        ) {
            resetting = false
            events.onReset()
        }
    }
}

/** The entries under their sections, indented as they are nested. */
@Composable
private fun RunEntries(items: List<StandaloneChecklistItem>, onToggle: (String, Boolean) -> Unit) {
    val tree = remember(items) { ChecklistTree(items.map { ChecklistPlace(it.id, it.parentId, it.section) }) }
    val byId = items.associateBy { it.id }
    val colors = MaterialTheme.colorScheme
    var shown = ""
    tree.rows.forEach { row ->
        val item = byId[row.place.id] ?: return@forEach
        if (row.place.section != shown) {
            shown = row.place.section
            Text(shown, style = MaterialTheme.typography.titleMedium)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = item.done, role = Role.Checkbox) { onToggle(item.id, it) }
                .padding(start = INDENT * row.depth, top = AppTheme.spacing.item, bottom = AppTheme.spacing.item),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = item.done, onCheckedChange = null)
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
                color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
            )
        }
    }
}
