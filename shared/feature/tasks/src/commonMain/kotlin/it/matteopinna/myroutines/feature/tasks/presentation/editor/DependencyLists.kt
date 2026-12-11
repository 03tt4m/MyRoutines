package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_done
import it.matteopinna.myroutines.feature.tasks.resources.deps_empty
import it.matteopinna.myroutines.feature.tasks.resources.deps_kind_hint
import it.matteopinna.myroutines.feature.tasks.resources.deps_needed_by
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_and
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_hint_or
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_or
import it.matteopinna.myroutines.feature.tasks.resources.deps_operator_title
import it.matteopinna.myroutines.feature.tasks.resources.deps_remove
import it.matteopinna.myroutines.feature.tasks.resources.deps_use_groups
import it.matteopinna.myroutines.feature.tasks.resources.deps_waits_for
import org.jetbrains.compose.resources.stringResource

/** The flat prerequisites and the tasks waiting for this one, used when there is no condition tree. */
@Composable
internal fun FlatDependencies(
    links: TaskDependencies,
    onKindChange: (DependencyLink, DependencyKind) -> Unit,
    onOperatorChange: (DependencyOperator) -> Unit,
    onRemove: (DependencyLink) -> Unit,
    onTreeChange: (DependencyNode?) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    if (links.prerequisites.isEmpty() && links.dependents.isEmpty()) {
        Hint(stringResource(Res.string.deps_empty))
    }
    if (links.prerequisites.isNotEmpty()) {
        PrerequisiteList(links, onKindChange, onOperatorChange, onRemove, onOpenTask)
    }
    if (links.dependents.isNotEmpty()) {
        DependentList(links.dependents, onOpenTask)
    }
    if (links.prerequisites.isNotEmpty()) {
        TextButton(onClick = { onTreeChange(DependencyNode.of(links.prerequisites, links.operator)) }) {
            Text(stringResource(Res.string.deps_use_groups))
        }
    }
}

@Composable
private fun PrerequisiteList(
    links: TaskDependencies,
    onKindChange: (DependencyLink, DependencyKind) -> Unit,
    onOperatorChange: (DependencyOperator) -> Unit,
    onRemove: (DependencyLink) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(stringResource(Res.string.deps_waits_for), style = MaterialTheme.typography.labelLarge)
        if (links.prerequisites.any { it.kind == DependencyKind.STRICT }) {
            OperatorChoice(links.operator, onOperatorChange)
        }
        links.prerequisites.forEach { link ->
            LinkRow(link, onOpen = { onOpenTask(link.taskId) }) {
                KindMenu(link.kind) { onKindChange(link, it) }
                IconButton(onClick = { onRemove(link) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.deps_remove, link.title))
                }
            }
        }
        if (links.operator == DependencyOperator.OR) Hint(stringResource(Res.string.deps_operator_hint_or))
        Hint(stringResource(Res.string.deps_kind_hint))
    }
}

/** All or at least one of the strict prerequisites, as siblings of the list column. */
@Composable
private fun OperatorChoice(
    operator: DependencyOperator,
    onChange: (DependencyOperator) -> Unit,
) {
    Text(stringResource(Res.string.deps_operator_title), style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = operator == DependencyOperator.AND,
            onClick = { onChange(DependencyOperator.AND) },
            label = { Text(stringResource(Res.string.deps_operator_and)) },
        )
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = operator == DependencyOperator.OR,
            onClick = { onChange(DependencyOperator.OR) },
            label = { Text(stringResource(Res.string.deps_operator_or)) },
        )
    }
}

@Composable
private fun DependentList(
    dependents: List<DependencyLink>,
    onOpenTask: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(stringResource(Res.string.deps_needed_by), style = MaterialTheme.typography.labelLarge)
        dependents.forEach { link ->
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

@Composable
private fun LinkRow(
    link: DependencyLink,
    onOpen: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val open = link.state.isOpen
    val blocking = open && link.kind == DependencyKind.STRICT
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(
                    min = 48.dp,
                ).clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(
            if (open) Icons.Rounded.Lock else Icons.Rounded.CheckCircle,
            contentDescription = if (open) null else stringResource(Res.string.deps_done),
            tint = if (blocking) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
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
