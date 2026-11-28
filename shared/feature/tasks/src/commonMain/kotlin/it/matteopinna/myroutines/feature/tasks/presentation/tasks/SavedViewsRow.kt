package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.SAVED_VIEW_NAME_MAX
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_confirm
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_delete
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_exists
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_name
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_text
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_title
import it.matteopinna.myroutines.feature.tasks.resources.saved_views_save
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the saved views row. */
internal class SavedViewActions(
    val onApply: (SavedTaskView) -> Unit,
    val onSave: (String) -> Unit,
    val onDelete: (SavedTaskView) -> Unit,
)

/**
 * Saved views (spec §3 "Custom saved views"): one chip per view, selected when its setup is on screen,
 * and "Salva vista" to keep the current one. The selected chip has the cross that deletes it (with Annulla).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SavedViewsRow(
    views: List<SavedTaskView>,
    active: SavedTaskView?,
    actions: SavedViewActions,
) {
    var saving by rememberSaveable { mutableStateOf(false) }
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        views.forEach { view ->
            val selected = view.id == active?.id
            FilterChip(
                selected = selected,
                onClick = { actions.onApply(view) },
                label = { Text(view.name) },
                trailingIcon =
                    if (selected) {
                        {
                            IconButton(onClick = { actions.onDelete(view) }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(Res.string.saved_view_delete, view.name),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
            )
        }
        if (active == null) {
            AssistChip(
                onClick = { saving = true },
                label = { Text(stringResource(Res.string.saved_views_save)) },
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
    if (saving) {
        SaveViewDialog(
            existing = views,
            onSave = { name ->
                saving = false
                actions.onSave(name)
            },
            onDismiss = { saving = false },
        )
    }
}

@Composable
private fun SaveViewDialog(
    existing: List<SavedTaskView>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val clean = name.trim()
    val replaces = clean.isNotEmpty() && existing.any { it.name.equals(clean, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.saved_view_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(stringResource(Res.string.saved_view_text))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(SAVED_VIEW_NAME_MAX) },
                    label = { Text(stringResource(Res.string.saved_view_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (replaces) {
                    Text(
                        stringResource(Res.string.saved_view_exists),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(clean) }, enabled = clean.isNotEmpty()) {
                Text(stringResource(Res.string.saved_view_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
