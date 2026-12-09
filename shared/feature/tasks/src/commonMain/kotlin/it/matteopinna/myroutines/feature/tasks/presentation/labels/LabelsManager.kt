package it.matteopinna.myroutines.feature.tasks.presentation.labels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.common.ColorPicker
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.label_add
import it.matteopinna.myroutines.feature.tasks.resources.label_categories
import it.matteopinna.myroutines.feature.tasks.resources.label_category_hint
import it.matteopinna.myroutines.feature.tasks.resources.label_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.label_edit
import it.matteopinna.myroutines.feature.tasks.resources.label_name
import it.matteopinna.myroutines.feature.tasks.resources.label_new_category
import it.matteopinna.myroutines.feature.tasks.resources.label_new_tag
import it.matteopinna.myroutines.feature.tasks.resources.label_tags
import it.matteopinna.myroutines.feature.tasks.resources.label_tags_hint
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Categories and tags, for the settings page: add, rename, recolour, delete. */
@Composable
fun LabelsManager(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<LabelsViewModel>()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editing by remember { mutableStateOf<Pair<Label, Boolean>?>(null) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SectionHeader(stringResource(Res.string.label_categories))
        Hint(stringResource(Res.string.label_category_hint))
        categories.forEach { LabelRow(it) { editing = it to true } }
        CaptureField(
            placeholder = stringResource(Res.string.label_new_category),
            actionLabel = stringResource(Res.string.label_add),
            onSubmit = viewModel::addCategory,
            modifier = Modifier.fillMaxWidth(),
        )
        SectionHeader(stringResource(Res.string.label_tags))
        Hint(stringResource(Res.string.label_tags_hint))
        tags.forEach { LabelRow(it) { editing = it to false } }
        CaptureField(
            placeholder = stringResource(Res.string.label_new_tag),
            actionLabel = stringResource(Res.string.label_add),
            onSubmit = viewModel::addTag,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    editing?.let { (label, isCategory) ->
        LabelDialog(
            initial = label,
            onDismiss = { editing = null },
            onSave = {
                editing = null
                viewModel.save(it, isCategory)
            },
            onDelete = {
                editing = null
                viewModel.delete(label, isCategory)
            },
        )
    }
}

@Composable
private fun LabelRow(label: Label, onEdit: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(
                min = 48.dp,
            ).clickable(role = Role.Button, onClick = onEdit)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        ColorDot(labelColor(label.color))
        Text(label.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = onEdit) { Text(stringResource(Res.string.label_edit)) }
    }
}

@Composable
private fun LabelDialog(initial: Label, onDismiss: () -> Unit, onSave: (Label) -> Unit, onDelete: () -> Unit) {
    var label by remember(initial.id) { mutableStateOf(initial) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.label_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                OutlinedTextField(
                    value = label.name,
                    onValueChange = { label = label.copy(name = it) },
                    label = { Text(stringResource(Res.string.label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ColorPicker(label.color) { label = label.copy(color = it) }
                if (confirmDelete) {
                    Text(stringResource(Res.string.label_delete_text), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(label) },
                enabled = label.name.isNotBlank(),
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            Row {
                IconButton(onClick = { if (confirmDelete) onDelete() else confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
}
