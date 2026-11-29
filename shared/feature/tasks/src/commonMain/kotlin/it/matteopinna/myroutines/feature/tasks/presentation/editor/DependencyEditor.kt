package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.deps_add
import it.matteopinna.myroutines.feature.tasks.resources.deps_done
import it.matteopinna.myroutines.feature.tasks.resources.deps_empty
import it.matteopinna.myroutines.feature.tasks.resources.deps_kind_OPTIONAL
import it.matteopinna.myroutines.feature.tasks.resources.deps_kind_RECOMMENDED
import it.matteopinna.myroutines.feature.tasks.resources.deps_kind_STRICT
import it.matteopinna.myroutines.feature.tasks.resources.deps_kind_hint
import it.matteopinna.myroutines.feature.tasks.resources.deps_needed_by
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_and
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_hint_or
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_or
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_title
import it.matteopinna.myroutines.feature.tasks.resources.deps_pick_empty
import it.matteopinna.myroutines.feature.tasks.resources.deps_pick_search
import it.matteopinna.myroutines.feature.tasks.resources.deps_pick_title
import it.matteopinna.myroutines.feature.tasks.resources.deps_remove
import it.matteopinna.myroutines.feature.tasks.resources.deps_title
import it.matteopinna.myroutines.feature.tasks.resources.deps_use_groups
import it.matteopinna.myroutines.feature.tasks.resources.deps_waits_for
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What this task waits for (editable) and what waits for it (read only, tap to open). */
@Composable
internal fun DependenciesSection(
    links: TaskDependencies,
    candidates: List<Task>,
    tree: DependencyNode?,
    fieldNames: Map<String, String>,
    onAdd: (Task) -> Unit,
    onKindChange: (DependencyLink, DependencyKind) -> Unit,
    onOperatorChange: (DependencyOperator) -> Unit,
    onRemove: (DependencyLink) -> Unit,
    onTreeChange: (DependencyNode?) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.deps_title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { picking = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.deps_add))
            }
        }
        if (tree != null) {
            TreeEditor(
                node = tree,
                candidates = candidates,
                fieldNames = fieldNames,
                onChange = onTreeChange,
                onClear = { onTreeChange(null) },
                onOpenTask = onOpenTask,
            )
        } else {
            if (links.prerequisites.isEmpty() && links.dependents.isEmpty()) {
                Hint(stringResource(Res.string.deps_empty))
            }
            if (links.prerequisites.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                    Text(stringResource(Res.string.deps_waits_for), style = MaterialTheme.typography.labelLarge)
                    if (links.prerequisites.any { it.kind == DependencyKind.STRICT }) {
                        Text(
                            stringResource(Res.string.deps_operator_title),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                            FilterChip(
                                selected = links.operator == DependencyOperator.AND,
                                onClick = { onOperatorChange(DependencyOperator.AND) },
                                label = { Text(stringResource(Res.string.deps_operator_and)) },
                            )
                            FilterChip(
                                selected = links.operator == DependencyOperator.OR,
                                onClick = { onOperatorChange(DependencyOperator.OR) },
                                label = { Text(stringResource(Res.string.deps_operator_or)) },
                            )
                        }
                    }
                    links.prerequisites.forEach { link ->
                        LinkRow(link, onOpen = { onOpenTask(link.taskId) }) {
                            KindMenu(link.kind) { onKindChange(link, it) }
                            IconButton(onClick = { onRemove(link) }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(Res.string.deps_remove, link.title),
                                )
                            }
                        }
                    }
                    if (links.operator == DependencyOperator.OR) Hint(stringResource(Res.string.deps_operator_hint_or))
                    Hint(stringResource(Res.string.deps_kind_hint))
                }
            }
            if (links.dependents.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                    Text(stringResource(Res.string.deps_needed_by), style = MaterialTheme.typography.labelLarge)
                    links.dependents.forEach { link ->
                        LinkRow(link, onOpen = { onOpenTask(link.taskId) }) {
                            Text(
                                stringResource(KIND_LABELS.getValue(link.kind)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (links.prerequisites.isNotEmpty()) {
                TextButton(onClick = { onTreeChange(DependencyNode.of(links.prerequisites, links.operator)) }) {
                    Text(stringResource(Res.string.deps_use_groups))
                }
            }
        }
    }
    if (picking) {
        TaskPickerDialog(
            candidates = candidates,
            onDismiss = { picking = false },
            onPick = {
                picking = false
                onAdd(it)
            },
        )
    }
}

@Composable
private fun LinkRow(link: DependencyLink, onOpen: () -> Unit, trailing: @Composable () -> Unit) {
    val open = link.state.isOpen
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(
            if (open) Icons.Rounded.Lock else Icons.Rounded.CheckCircle,
            contentDescription = if (open) null else stringResource(Res.string.deps_done),
            tint =
                if (open &&
                    link.kind == DependencyKind.STRICT
                ) {
                    AppTheme.semanticColors.warning
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
        Text(
            link.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (open) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
internal fun KindMenu(kind: DependencyKind, onSelected: (DependencyKind) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(KIND_LABELS.getValue(kind)))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DependencyKind.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(KIND_LABELS.getValue(option))) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

/** Searchable list of open tasks. */
@Composable
internal fun TaskPickerDialog(candidates: List<Task>, onDismiss: () -> Unit, onPick: (Task) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = candidates.filter { it.title.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.deps_pick_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.deps_pick_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (shown.isEmpty()) {
                    Hint(stringResource(Res.string.deps_pick_empty))
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(shown, key = { it.id }) { task ->
                            Text(
                                task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().clickable { onPick(task) }.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val KIND_LABELS: Map<DependencyKind, StringResource> =
    mapOf(
        DependencyKind.STRICT to Res.string.deps_kind_STRICT,
        DependencyKind.RECOMMENDED to Res.string.deps_kind_RECOMMENDED,
        DependencyKind.OPTIONAL to Res.string.deps_kind_OPTIONAL,
    )
