package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.database.ChecklistReset
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.unsavedChangesGuard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add
import it.matteopinna.myroutines.feature.tasks.resources.checklist_context
import it.matteopinna.myroutines.feature.tasks.resources.checklist_delete
import it.matteopinna.myroutines.feature.tasks.resources.checklist_item_new
import it.matteopinna.myroutines.feature.tasks.resources.checklist_items_hint
import it.matteopinna.myroutines.feature.tasks.resources.checklist_items_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_name
import it.matteopinna.myroutines.feature.tasks.resources.checklist_notes
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_every
import it.matteopinna.myroutines.feature.tasks.resources.checklist_save
import org.jetbrains.compose.resources.stringResource

/**
 * Creating or changing a checklist, apart from using it: name, context, notes, when the ticks clear by
 * themselves and, for a new one, the first items. Leaving with changes asks first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChecklistForm(
    initial: StandaloneChecklist?,
    onSave: (StandaloneChecklist, List<String>) -> Unit,
    onClose: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var context by remember(initial?.id) { mutableStateOf(initial?.context.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var reset by remember(initial?.id) { mutableStateOf(initial?.resetEvery ?: ChecklistReset.MANUAL) }
    var newItem by remember { mutableStateOf("") }
    val itemTitles = remember(initial?.id) { mutableStateListOf<String>() }
    val dirty =
        title != initial?.title.orEmpty() ||
            context != initial?.context.orEmpty() ||
            notes != initial?.notes.orEmpty() ||
            reset != (initial?.resetEvery ?: ChecklistReset.MANUAL) ||
            itemTitles.isNotEmpty()
    val leave = unsavedChangesGuard(dirty, onClose)
    val save = {
        val base = initial ?: StandaloneChecklist("", "", 0, 0, null, 0)
        onSave(
            base.copy(title = title.trim(), context = context, notes = notes.trim(), resetEvery = reset),
            itemTitles.toList(),
        )
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            CancelButton(leave)
            Button(onClick = save, enabled = title.isNotBlank()) { Text(stringResource(Res.string.checklist_save)) }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(Res.string.checklist_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ContextChips(context) { context = it }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(Res.string.checklist_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        ResetChips(reset) { reset = it }
        SectionHeader(stringResource(Res.string.checklist_items_title))
        NewItems(initial == null, itemTitles, newItem) { newItem = it }
        if (onDelete != null) {
            OutlinedButton(onClick = onDelete) {
                Text(stringResource(Res.string.checklist_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextChips(selected: String, onSelect: (String) -> Unit) {
    SectionHeader(stringResource(Res.string.checklist_context))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        ChecklistContext.entries.forEach { option ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == option.name,
                onClick = { onSelect(if (selected == option.name) "" else option.name) },
                label = { Text(stringResource(option.label)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResetChips(selected: ChecklistReset, onSelect: (ChecklistReset) -> Unit) {
    SectionHeader(stringResource(Res.string.checklist_reset_every))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        ChecklistReset.entries.forEach { option ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
    }
}

@Composable
private fun NewItems(
    isNew: Boolean,
    itemTitles: MutableList<String>,
    draft: String,
    onDraft: (String) -> Unit,
) {
    if (!isNew) {
        Text(
            stringResource(Res.string.checklist_items_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    itemTitles.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraft,
            placeholder = { Text(stringResource(Res.string.checklist_item_new)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = {
                if (draft.isNotBlank()) itemTitles.add(draft.trim())
                onDraft("")
            },
        ) { Text(stringResource(Res.string.checklist_add)) }
    }
}
