package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DependencyCondition
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_add_condition
import it.matteopinna.myroutines.feature.tasks.resources.deps_add_group
import it.matteopinna.myroutines.feature.tasks.resources.deps_add_rule
import it.matteopinna.myroutines.feature.tasks.resources.deps_group
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_and
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_or
import it.matteopinna.myroutines.feature.tasks.resources.deps_pick_task
import it.matteopinna.myroutines.feature.tasks.resources.deps_remove
import it.matteopinna.myroutines.feature.tasks.resources.deps_remove_group
import it.matteopinna.myroutines.feature.tasks.resources.deps_tree_clear
import it.matteopinna.myroutines.feature.tasks.resources.deps_tree_title
import it.matteopinna.myroutines.feature.tasks.resources.deps_waits_for
import it.matteopinna.myroutines.feature.tasks.resources.deps_when
import org.jetbrains.compose.resources.stringResource

/**
 * Editor of a nested dependency tree (spec §3, ADR 0006): groups combine their children with AND/OR and can
 * be nested. The flat editor stays available for tasks without a tree; "Trasforma in gruppi" converts it.
 */
@Composable
internal fun TreeEditor(
    node: DependencyNode,
    candidates: List<Task>,
    fieldNames: Map<String, String>,
    onChange: (DependencyNode) -> Unit,
    onClear: () -> Unit,
    onOpenTask: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.deps_tree_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClear) { Text(stringResource(Res.string.deps_tree_clear)) }
        }
        NodeEditor(node, candidates, fieldNames, onChange, onRemove = null, onOpenTask, depth = 0)
    }
}

@Composable
private fun NodeEditor(
    node: DependencyNode,
    candidates: List<Task>,
    fieldNames: Map<String, String>,
    onChange: (DependencyNode) -> Unit,
    onRemove: (() -> Unit)?,
    onOpenTask: (String) -> Unit,
    depth: Int,
) {
    when (node) {
        is DependencyNode.Task -> LeafEditor(node, candidates, onChange, onRemove, onOpenTask)
        is DependencyNode.Group -> GroupEditor(node, candidates, fieldNames, onChange, onRemove, onOpenTask, depth)
        is DependencyNode.When -> WhenEditor(node, candidates, fieldNames, onChange, onRemove, onOpenTask, depth)
    }
}

@Composable
private fun WhenEditor(
    node: DependencyNode.When,
    candidates: List<Task>,
    fieldNames: Map<String, String>,
    onChange: (DependencyNode) -> Unit,
    onRemove: (() -> Unit)?,
    onOpenTask: (String) -> Unit,
    depth: Int,
) {
    val condition = node.condition
    val taskTitle =
        condition.entityId?.let { id -> candidates.firstOrNull { it.id == id }?.title ?: id }.orEmpty()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.deps_when, "$taskTitle · ${condition.summary(fieldNames)}"),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.deps_remove_group))
                }
            }
        }
        if (condition is DependencyCondition.FieldIs) {
            var values by rememberSaveable(condition.fieldId) { mutableStateOf(condition.values.joinToString(",")) }
            OutlinedTextField(
                value = values,
                onValueChange = {
                    values = it
                    onChange(
                        node.copy(
                            condition =
                                condition.copy(
                                    values =
                                        it
                                            .split(',')
                                            .map(String::trim)
                                            .filter(String::isNotEmpty)
                                            .toSet(),
                                ),
                        ),
                    )
                },
                label = { Text(fieldNames[condition.fieldId] ?: condition.fieldId) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        NodeEditor(
            node.node,
            candidates,
            fieldNames,
            onChange = { onChange(node.copy(node = it)) },
            onRemove = null,
            onOpenTask,
            depth + 1,
        )
    }
}

private fun DependencyCondition.summary(fieldNames: Map<String, String>): String =
    when (this) {
        is DependencyCondition.StateIs -> state.name
        is DependencyCondition.FieldIs -> (fieldNames[fieldId] ?: fieldId) + " = " + values.joinToString(",")
        is DependencyCondition.PlaceIs -> places.joinToString(",")
        is DependencyCondition.CalendarEventOn -> day.toString()
    }

@Composable
private fun LeafEditor(
    node: DependencyNode.Task,
    candidates: List<Task>,
    onChange: (DependencyNode) -> Unit,
    onRemove: (() -> Unit)?,
    onOpenTask: (String) -> Unit,
) {
    var picking by rememberSaveable(node.taskId) { mutableStateOf(node.taskId.isBlank()) }
    val picked = candidates.firstOrNull { it.id == node.taskId }
    val pickLabel = stringResource(Res.string.deps_pick_task)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            picked?.title ?: node.taskId.ifBlank { pickLabel },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).clickable { picking = true },
        )
        KindMenu(node.kind) { onChange(node.copy(kind = it)) }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.deps_remove, picked?.title.orEmpty()),
                )
            }
        }
    }
    if (picking) {
        TaskPickerDialog(
            candidates = candidates,
            onDismiss = { picking = false },
            onPick = {
                picking = false
                onChange(node.copy(taskId = it.id))
            },
        )
    }
}

@Composable
private fun GroupEditor(
    node: DependencyNode.Group,
    candidates: List<Task>,
    fieldNames: Map<String, String>,
    onChange: (DependencyNode) -> Unit,
    onRemove: (() -> Unit)?,
    onOpenTask: (String) -> Unit,
    depth: Int,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            Text(
                if (depth == 0) stringResource(Res.string.deps_waits_for) else stringResource(Res.string.deps_group),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = node.operator == DependencyOperator.AND,
                onClick = { onChange(node.copy(operator = DependencyOperator.AND)) },
                label = { Text(stringResource(Res.string.deps_operator_and)) },
            )
            FilterChip(
                selected = node.operator == DependencyOperator.OR,
                onClick = { onChange(node.copy(operator = DependencyOperator.OR)) },
                label = { Text(stringResource(Res.string.deps_operator_or)) },
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.deps_remove_group))
                }
            }
        }
        node.children.forEachIndexed { index, child ->
            NodeEditor(
                child,
                candidates,
                fieldNames,
                onChange = { updated ->
                    onChange(node.copy(children = node.children.toMutableList().apply { set(index, updated) }))
                },
                onRemove = {
                    onChange(node.copy(children = node.children.filterIndexed { i, _ -> i != index }))
                },
                onOpenTask = onOpenTask,
                depth = depth + 1,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            TextButton(onClick = { onChange(node.copy(children = node.children + DependencyNode.Task(""))) }) {
                Text(stringResource(Res.string.deps_add_condition))
            }
            TextButton(
                onClick = {
                    onChange(
                        node.copy(
                            children =
                                node.children + DependencyNode.Group(DependencyOperator.AND, emptyList()),
                        ),
                    )
                },
            ) { Text(stringResource(Res.string.deps_add_group)) }
            TextButton(
                onClick = {
                    onChange(
                        node.copy(
                            children =
                                node.children +
                                    DependencyNode.When(
                                        DependencyCondition.StateIs("", TaskState.TODO),
                                        DependencyNode.Task(""),
                                    ),
                        ),
                    )
                },
            ) { Text(stringResource(Res.string.deps_add_rule)) }
        }
    }
}
