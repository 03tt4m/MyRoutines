package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_group_empty
import it.matteopinna.myroutines.feature.tasks.resources.duration_LONG
import it.matteopinna.myroutines.feature.tasks.resources.duration_NONE
import it.matteopinna.myroutines.feature.tasks.resources.duration_QUICK
import it.matteopinna.myroutines.feature.tasks.resources.duration_SHORT
import it.matteopinna.myroutines.feature.tasks.resources.group_closed
import it.matteopinna.myroutines.feature.tasks.resources.group_priority_none
import it.matteopinna.myroutines.feature.tasks.resources.grouping_CUSTOM_FIELD
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DATE
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DURATION
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PRIORITY
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PROJECT
import it.matteopinna.myroutines.feature.tasks.resources.grouping_STATE
import it.matteopinna.myroutines.feature.tasks.resources.grouping_custom_field_field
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
internal fun groupTitle(
    key: GroupKey,
    projects: Map<String, Project>,
    customFieldChoices: List<TaskCustomFieldChoices> = emptyList(),
): String =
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

        is GroupKey.ByCustomField -> {
            key.value?.let { value ->
                customFieldChoices
                    .firstOrNull { it.field.id == key.fieldId }
                    ?.options
                    ?.firstOrNull { it.value == value }
                    ?.label ?: value
            } ?: stringResource(Res.string.custom_field_group_empty)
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
        TaskGrouping.CUSTOM_FIELD -> Res.string.grouping_CUSTOM_FIELD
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
    customFieldChoices: List<TaskCustomFieldChoices>,
    customFieldGroupingId: String?,
    onGrouping: (TaskGrouping) -> Unit,
    onCustomFieldGrouping: (String) -> Unit,
    onLayout: (TaskLayout) -> Unit,
) {
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        var open by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { open = true }) {
                val selectedField =
                    customFieldChoices
                        .firstOrNull { it.field.id == customFieldGroupingId }
                        ?.takeIf { grouping == TaskGrouping.CUSTOM_FIELD }
                val groupingName =
                    selectedField?.let { stringResource(Res.string.grouping_custom_field_field, it.field.name) }
                        ?: stringResource(grouping.label())
                Text("${stringResource(Res.string.grouping_title)}: $groupingName")
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                TaskGrouping.entries.filterNot { it == TaskGrouping.CUSTOM_FIELD }.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.label())) },
                        onClick = {
                            open = false
                            onGrouping(option)
                        },
                    )
                }
                customFieldChoices.forEach { choices ->
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(Res.string.grouping_custom_field_field, choices.field.name))
                        },
                        onClick = {
                            open = false
                            onCustomFieldGrouping(choices.field.id)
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
    val drag = remember { BoardDrag() }
    // A plain scrolling row, so the column a card is dragged from stays composed while the board scrolls.
    val scroll = rememberScrollState()
    val edge = with(LocalDensity.current) { EDGE_SCROLL.toPx() }
    // While a card is held near the left or right edge, the columns scroll that way.
    LaunchedEffect(drag.task != null) {
        while (drag.task != null) {
            val bounds = drag.boardBounds
            val x = drag.pointer.x
            when {
                bounds != null && x < bounds.left + edge -> scroll.scrollBy(-EDGE_STEP)
                bounds != null && x > bounds.right - edge -> scroll.scrollBy(EDGE_STEP)
            }
            kotlinx.coroutines.delay(EDGE_TICK_MS)
        }
    }
    Box(modifier.onGloballyPositioned { drag.boardBounds = it.boundsInRoot() }) {
        Row(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .horizontalScroll(scroll)
                    .padding(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            state.groups.forEach { group ->
                BoardColumn(group, state, selectedId, actions, drag)
            }
        }
        val dragged = drag.task
        val bounds = drag.boardBounds
        if (dragged != null && bounds != null) {
            DragChip(dragged.title, drag.pointer - bounds.topLeft)
        }
    }
}

/** What a long press and drag of a card needs: the card in hand, where it is, and where the columns are. */
internal class BoardDrag {
    var task: Task? by mutableStateOf(null)
    var pointer: Offset by mutableStateOf(Offset.Zero)
    var boardBounds: Rect? = null
    val columns: SnapshotStateMap<String, Rect> = mutableStateMapOf()
    private var targets: List<GroupKey> = emptyList()

    /** The column under the pointer where the card in hand can go, if any. */
    val hovered: GroupKey?
        get() = targets.firstOrNull { columns[it.toString()]?.contains(pointer) == true }

    fun start(task: Task, at: Offset, targets: List<GroupKey>) {
        this.task = task
        this.targets = targets
        pointer = at
    }

    fun end(): Pair<Task, GroupKey>? {
        val held = task
        val target = hovered
        task = null
        targets = emptyList()
        return if (held != null && target != null) held to target else null
    }
}

private val EDGE_SCROLL = 48.dp
private const val EDGE_STEP = 24f
private const val EDGE_TICK_MS = 16L

@Composable
private fun DragChip(title: String, at: Offset) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
        modifier =
            Modifier
                .zIndex(1f)
                .width(COLUMN_WIDTH - 40.dp)
                .offset {
                    androidx.compose.ui.unit
                        .IntOffset(at.x.toInt(), at.y.toInt())
                },
    ) {
        Text(title, maxLines = 1, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun BoardColumn(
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
