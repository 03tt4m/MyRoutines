package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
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
import it.matteopinna.myroutines.feature.tasks.resources.deps_waits_for
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LeafEditor(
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
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { picking = true },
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
internal fun GroupEditor(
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
