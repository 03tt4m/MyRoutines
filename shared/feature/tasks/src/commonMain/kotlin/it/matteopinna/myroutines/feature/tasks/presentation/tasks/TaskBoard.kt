package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.DurationBucket
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.batch_no_project
import it.matteopinna.myroutines.feature.tasks.resources.board_move
import it.matteopinna.myroutines.feature.tasks.resources.board_move_task
import it.matteopinna.myroutines.feature.tasks.resources.duration_LONG
import it.matteopinna.myroutines.feature.tasks.resources.duration_NONE
import it.matteopinna.myroutines.feature.tasks.resources.duration_QUICK
import it.matteopinna.myroutines.feature.tasks.resources.duration_SHORT
import it.matteopinna.myroutines.feature.tasks.resources.group_closed
import it.matteopinna.myroutines.feature.tasks.resources.group_priority_none
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DATE
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DURATION
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PRIORITY
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PROJECT
import it.matteopinna.myroutines.feature.tasks.resources.grouping_STATE
import it.matteopinna.myroutines.feature.tasks.resources.grouping_title
import it.matteopinna.myroutines.feature.tasks.resources.layout_BOARD
import it.matteopinna.myroutines.feature.tasks.resources.layout_LIST
import it.matteopinna.myroutines.feature.tasks.resources.layout_TIMELINE
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import it.matteopinna.myroutines.feature.tasks.presentation.editor.label as stateLabel

private val COLUMN_WIDTH = 300.dp

/** The title of a group, in the list as a section header and on the board as a column title. */
@Composable
internal fun groupTitle(key: GroupKey, projects: Map<String, Project>): String =
    when (key) {
        is GroupKey.Date -> {
            stringResource(key.section.label())
        }

        is GroupKey.ByPriority -> {
            if (key.priority == Priority.NONE) {
                stringResource(Res.string.group_priority_none)
            } else {
                stringResource(key.priority.label())
            }
        }

        is GroupKey.ByProject -> {
            key.projectId?.let { projects[it]?.name } ?: stringResource(Res.string.batch_no_project)
        }

        is GroupKey.ByDuration -> {
            stringResource(key.bucket.label())
        }

        is GroupKey.ByState -> {
            stringResource(key.state.stateLabel())
        }

        GroupKey.Closed -> {
            stringResource(Res.string.group_closed)
        }
    }

/** Overdue stands out in red, as in the list; the other groups keep the quiet header colour. */
@Composable
internal fun groupColor(key: GroupKey): Color =
    if (key == GroupKey.Date(TaskSection.OVERDUE)) {
        AppTheme.semanticColors.negative
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

private fun DurationBucket.label(): StringResource =
    when (this) {
        DurationBucket.QUICK -> Res.string.duration_QUICK
        DurationBucket.SHORT -> Res.string.duration_SHORT
        DurationBucket.LONG -> Res.string.duration_LONG
        DurationBucket.NONE -> Res.string.duration_NONE
    }

private fun TaskGrouping.label(): StringResource =
    when (this) {
        TaskGrouping.DATE -> Res.string.grouping_DATE
        TaskGrouping.PRIORITY -> Res.string.grouping_PRIORITY
        TaskGrouping.PROJECT -> Res.string.grouping_PROJECT
        TaskGrouping.DURATION -> Res.string.grouping_DURATION
        TaskGrouping.STATE -> Res.string.grouping_STATE
    }

private fun TaskLayout.label(): StringResource =
    when (this) {
        TaskLayout.LIST -> Res.string.layout_LIST
        TaskLayout.BOARD -> Res.string.layout_BOARD
        TaskLayout.TIMELINE -> Res.string.layout_TIMELINE
    }

/** "Raggruppa per" menu and the Elenco/Bacheca/Timeline switch, remembered on this device. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplayRow(
    grouping: TaskGrouping,
    layout: TaskLayout,
    onGrouping: (TaskGrouping) -> Unit,
    onLayout: (TaskLayout) -> Unit,
) {
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        var open by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { open = true }) {
                Text("${stringResource(Res.string.grouping_title)}: ${stringResource(grouping.label())}")
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                TaskGrouping.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.label())) },
                        onClick = {
                            open = false
                            onGrouping(option)
                        },
                    )
                }
            }
        }
        val layouts = TaskLayout.entries
        SingleChoiceSegmentedButtonRow {
            layouts.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == layout,
                    onClick = { onLayout(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, layouts.size),
                    icon = {},
                    label = { Text(stringResource(option.label()), maxLines = 1) },
                )
            }
        }
    }
}

/** Callbacks of a card on the board, the same as a row of the list plus the move. */
internal class BoardActions(
    val onToggle: (Task) -> Unit,
    val onOpen: (Task) -> Unit,
    val onPick: (Task) -> Unit,
    val onDelete: (Task) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
)

/**
 * Kanban board (spec §3 Views): one column per group, scrolled sideways. In a grouping by priority,
 * project or state each card has "Sposta in", which changes that one field.
 */
@Composable
internal fun TaskBoard(
    state: TasksUiState,
    selectedId: String?,
    actions: BoardActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        items(state.groups, key = { it.key.toString() }) { group ->
            BoardColumn(group, state, selectedId, actions)
        }
    }
}

@Composable
private fun BoardColumn(
    group: TaskGroup,
    state: TasksUiState,
    selectedId: String?,
    actions: BoardActions,
) {
    val spacing = AppTheme.spacing
    Surface(
        modifier = Modifier.width(COLUMN_WIDTH).fillMaxHeight(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(spacing.cardPadding)) {
            ColumnHeader(group, state.projectNames)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
            ) {
                items(group.tasks, key = { it.id }) { task ->
                    BoardCard(task, state, selectedId, actions)
                }
            }
        }
    }
}

@Composable
private fun ColumnHeader(group: TaskGroup, projects: Map<String, Project>) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val project = (group.key as? GroupKey.ByProject)?.projectId?.let { projects[it] }
        if (project != null) ColorDot(labelColor(project.color))
        Text(
            text = groupTitle(group.key, projects),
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
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
        val targets = state.moveTargetsOf(task)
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
