package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.board_move
import it.matteopinna.myroutines.feature.tasks.resources.board_move_task
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BoardColumn(
    group: TaskGroup,
    state: TasksUiState,
    selectedId: String?,
    actions: BoardActions,
    drag: BoardDrag,
) {
    val spacing = AppTheme.spacing
    val key = group.key.toString()
    val hovered = drag.task != null && drag.hovered == group.key
    DisposableEffect(key) { onDispose { drag.columns.remove(key) } }
    Surface(
        modifier =
            Modifier
                .width(COLUMN_WIDTH)
                .fillMaxHeight()
                .onGloballyPositioned { drag.columns[key] = it.boundsInRoot() }
                .then(
                    if (hovered) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
                    } else {
                        Modifier
                    },
                ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(spacing.cardPadding)) {
            ColumnHeader(group, state.projectNames, state.customFieldChoices)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
            ) {
                items(group.tasks, key = { it.id }) { task ->
                    BoardCard(task, state, selectedId, actions, drag)
                }
            }
        }
    }
}

@Composable
private fun ColumnHeader(
    group: TaskGroup,
    projects: Map<String, Project>,
    customFieldChoices: List<TaskCustomFieldChoices>,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        val project = (group.key as? GroupKey.ByProject)?.projectId?.let { projects[it] }
        if (project != null) ColorDot(labelColor(project.color))
        Text(
            text = groupTitle(group.key, projects, customFieldChoices),
            style = MaterialTheme.typography.titleSmall,
            color = groupColor(group.key),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = group.tasks.size.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BoardCard(
    task: Task,
    state: TasksUiState,
    selectedId: String?,
    actions: BoardActions,
    drag: BoardDrag,
) {
    val targets = state.moveTargetsOf(task)
    var origin by remember { mutableStateOf(Offset.Zero) }
    val draggable =
        if (targets.isNotEmpty() && !state.selection.active) {
            Modifier.pointerInput(task.id, targets) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset -> drag.start(task, origin + offset, targets) },
                    onDrag = { change, amount ->
                        change.consume()
                        drag.pointer += amount
                    },
                    onDragEnd = { drag.end()?.let { (held, target) -> actions.onMove(held, target) } },
                    onDragCancel = { drag.end() },
                )
            }
        } else {
            Modifier
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = draggable.onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        TaskRow(
            task = task,
            today = state.today,
            onToggle = { actions.onToggle(task) },
            onOpen = { actions.onOpen(task) },
            modifier = Modifier.weight(1f),
            selected = task.id == selectedId,
            selecting = state.selection.active,
            picked = state.selection.isSelected(task.id),
            onPick = { actions.onPick(task) },
            onDelete = { actions.onDelete(task) },
        )
        if (targets.isNotEmpty() && !state.selection.active) {
            MoveMenu(task, targets, state.projectNames) { actions.onMove(task, it) }
        }
    }
}

@Composable
private fun MoveMenu(
    task: Task,
    targets: List<GroupKey>,
    projects: Map<String, Project>,
    onMove: (GroupKey) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.board_move_task, task.title))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.board_move),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            targets.forEach { target ->
                DropdownMenuItem(
                    text = { Text(groupTitle(target, projects)) },
                    onClick = {
                        open = false
                        onMove(target)
                    },
                )
            }
        }
    }
}
