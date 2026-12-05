package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditorStrings
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.editor_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_project
import it.matteopinna.myroutines.feature.tasks.resources.editor_project
import it.matteopinna.myroutines.feature.tasks.resources.editor_tag_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_tag_remove
import it.matteopinna.myroutines.feature.tasks.resources.editor_tags
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource

/** Picks one item or none from a short list, shown as a text button with a menu. */
@Composable
fun <T> LinkPicker(
    label: String,
    items: List<T>,
    selected: T?,
    noneLabel: String,
    name: (T) -> String,
    /** Null: the items have no colour and no dot is shown. */
    color: ((T) -> Int)?,
    onSelected: (T?) -> Unit,
    /** When provided, tapping "New…" opens a dialog and calls it with the typed name. */
    onAdd: ((String) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { open = true }) {
                val dot = selected?.let { item -> color?.invoke(item) }
                if (dot != null) ColorDot(labelColor(dot))
                Text(
                    selected?.let(name) ?: noneLabel,
                    modifier = Modifier.padding(start = if (dot != null) 8.dp else 0.dp),
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text(noneLabel) }, onClick = {
                    open = false
                    onSelected(null)
                })
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(name(item)) },
                        leadingIcon = color?.let { pick -> { ColorDot(labelColor(pick(item))) } },
                        onClick = {
                            open = false
                            onSelected(item)
                        },
                    )
                }
                if (onAdd != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(TaskEditorStrings.labelNewCategoryAction)) },
                        onClick = {
                            open = false
                            adding = true
                        },
                    )
                }
            }
        }
    }
    if (adding && onAdd != null) {
        AlertDialog(
            onDismissRequest = {
                adding = false
                newName = ""
            },
            title = { Text(stringResource(TaskEditorStrings.labelNewCategory)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAdd(newName)
                            adding = false
                            newName = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                ) { Text(stringResource(Res.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    adding = false
                    newName = ""
                }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}

@Composable
internal fun ProjectAndCategory(
    projects: List<Project>,
    categories: List<Label>,
    projectId: String?,
    categoryId: String?,
    onProject: (String?) -> Unit,
    onCategory: (String?) -> Unit,
) {
    LinkPicker(
        label = stringResource(Res.string.editor_project),
        items = projects,
        selected = projects.firstOrNull { it.id == projectId },
        noneLabel = stringResource(Res.string.editor_no_project),
        name = { it.name },
        color = { it.color },
        onSelected = { onProject(it?.id) },
    )
    LinkPicker(
        label = stringResource(Res.string.editor_category),
        items = categories,
        selected = categories.firstOrNull { it.id == categoryId },
        noneLabel = stringResource(Res.string.editor_no_category),
        name = { it.name },
        color = { it.color },
        onSelected = { onCategory(it?.id) },
    )
}

/** Linked tags as removable chips, other tags as suggestions, and a field for a new one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsEditor(
    linked: List<Label>,
    all: List<Label>,
    onToggle: (Label) -> Unit,
    onAdd: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    val add = {
        onAdd(text)
        text = ""
    }
    Text(stringResource(Res.string.editor_tags), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        linked.forEach { tag ->
            InputChip(
                selected = true,
                onClick = { onToggle(tag) },
                label = { Text(tag.name) },
                leadingIcon = { ColorDot(labelColor(tag.color)) },
                trailingIcon = {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.editor_tag_remove, tag.name),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        val linkedIds = linked.map { it.id }.toSet()
        val query = text.trim()
        all
            .filter { it.id !in linkedIds && (query.isEmpty() || it.name.contains(query, ignoreCase = true)) }
            .take(MAX_SUGGESTIONS)
            .forEach { tag ->
                AssistChip(
                    onClick = {
                        onToggle(tag)
                        text = ""
                    },
                    label = { Text(tag.name) },
                    leadingIcon = { ColorDot(labelColor(tag.color)) },
                )
            }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(stringResource(Res.string.editor_tag_add)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) add() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val MAX_SUGGESTIONS = 8
