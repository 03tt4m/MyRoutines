package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.SwipeAction
import it.matteopinna.myroutines.designsystem.component.SwipeActionRow
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.designsystem.theme.itemMotion
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor
import it.matteopinna.myroutines.feature.tasks.presentation.templates.FromTemplateButton
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateMenu
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_all
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_no
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_yes
import it.matteopinna.myroutines.feature.tasks.resources.editor_select_hint
import it.matteopinna.myroutines.feature.tasks.resources.filter_all
import it.matteopinna.myroutines.feature.tasks.resources.section_asap
import it.matteopinna.myroutines.feature.tasks.resources.section_completed
import it.matteopinna.myroutines.feature.tasks.resources.section_no_date
import it.matteopinna.myroutines.feature.tasks.resources.section_overdue
import it.matteopinna.myroutines.feature.tasks.resources.section_today
import it.matteopinna.myroutines.feature.tasks.resources.section_upcoming
import it.matteopinna.myroutines.feature.tasks.resources.tasks_empty
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.tasks_view_empty
import it.matteopinna.myroutines.feature.tasks.resources.view_all
import it.matteopinna.myroutines.feature.tasks.resources.view_blocked
import it.matteopinna.myroutines.feature.tasks.resources.view_ready
import it.matteopinna.myroutines.feature.tasks.resources.view_waiting
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val BOARD_EDITOR_WIDTH = 480.dp

/**
 * Wide window: list on the left, editor of the selected task on the right (style guide "elenco e dettaglio").
 * Narrow window or phone: the editor replaces the list, and back returns to it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TasksScreen(
    title: String,
    modifier: Modifier = Modifier,
    openTaskId: String? = null,
    onOpenTaskHandled: () -> Unit = {},
    onStartTimer: (String) -> Unit = {},
    filterProjectId: String? = null,
    onFilterHandled: () -> Unit = {},
) {
    val viewModel = koinViewModel<TasksViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by viewModel.taskTemplates.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    // A task opened from elsewhere (Oggi) becomes the selection once.
    // A project page asked for its tasks: the list opens filtered on it, with the device's board or timeline.
    LaunchedEffect(filterProjectId) {
        if (filterProjectId != null) {
            viewModel.setFilter(TaskFilter.ByProject(filterProjectId))
            onFilterHandled()
        }
    }
    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            selectedId = openTaskId
            onOpenTaskHandled()
        }
    }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        // Board and timeline need the whole width; the list leaves room for the editor.
        val fullWidth = state?.layout?.let { it != TaskLayout.LIST } == true
        val listWidth = minOf(maxWidth * 0.46f, LayoutWidths.listMax)
        val editorWidth = minOf(maxWidth * 0.4f, BOARD_EDITOR_WIDTH)
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            TaskList(
                title = title,
                state = state,
                selectedId = selectedId.takeIf { wide },
                onAdd = { viewModel.add(it) },
                templateMenu =
                    TemplateMenu(templates) { template ->
                        viewModel.addFromTemplate(template) {
                            selectedId =
                                it
                        }
                    },
                onToggle = viewModel::toggleCompleted,
                onOpen = { selectedId = it.id },
                onFilter = viewModel::setFilter,
                onView = viewModel::setView,
                onFit = viewModel::setFit,
                onCustomFieldFilters = viewModel::setCustomFieldFilters,
                onGrouping = viewModel::setGrouping,
                onCustomFieldGrouping = viewModel::setCustomFieldGrouping,
                onLayout = viewModel::setLayout,
                onMove = viewModel::move,
                onPick = viewModel::toggleSelected,
                onStartSelecting = viewModel::startSelecting,
                onSelectAll = viewModel::selectAll,
                onClearSelection = viewModel::clearSelection,
                onBatch = viewModel::requestBatch,
                onConfirmBatch = viewModel::confirmBatch,
                onDismissBatch = viewModel::dismissPreview,
                onSwipeToggle = viewModel::toggleCompleted,
                onDelete = viewModel::delete,
                savedViewActions =
                    SavedViewActions(viewModel::applySavedView, viewModel::saveCurrentView, viewModel::deleteSavedView),
                timelineActions =
                    TimelineActions(
                        onOpen = { selectedId = it },
                        onShift = viewModel::shiftTimeline,
                        onToday = viewModel::timelineToday,
                        onDays = viewModel::setTimelineDays,
                        onMoveDates = viewModel::shiftDates,
                        onMove = viewModel::move,
                    ),
                modifier = listModifier,
            )
        }
        if (wide && fullWidth) {
            // The board or timeline takes the whole width; the editor opens beside it only while a task is open.
            Row(Modifier.fillMaxSize()) {
                list(Modifier.weight(1f).fillMaxHeight())
                val id = selectedId
                if (id != null) {
                    Box(Modifier.width(editorWidth).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                        TaskEditor(
                            taskId = id,
                            onClose = { selectedId = null },
                            onOpenSubtask = { selectedId = it },
                            onStartTimer = onStartTimer,
                        )
                    }
                }
            }
        } else if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.width(listWidth).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    val id = selectedId
                    if (id == null) {
                        EmptyState(stringResource(Res.string.editor_select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        TaskEditor(
                            taskId = id,
                            onClose = { selectedId = null },
                            onOpenSubtask = { selectedId = it },
                            onStartTimer = onStartTimer,
                        )
                    }
                }
            }
        } else {
            val id = selectedId
            if (id == null) {
                list(Modifier.fillMaxSize())
            } else {
                BackHandler { selectedId = null }
                TaskEditor(
                    taskId = id,
                    onClose = { selectedId = null },
                    onOpenSubtask = { selectedId = it },
                    onStartTimer = onStartTimer,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TaskList(
    title: String,
    state: TasksUiState?,
    selectedId: String?,
    onAdd: (String) -> Unit,
    templateMenu: TemplateMenu,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    onFilter: (TaskFilter?) -> Unit,
    onView: (TaskView) -> Unit,
    onFit: (FitFilter) -> Unit,
    onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    onGrouping: (TaskGrouping) -> Unit,
    onCustomFieldGrouping: (String) -> Unit,
    onLayout: (TaskLayout) -> Unit,
    onMove: (Task, GroupKey) -> Unit,
    onPick: (Task) -> Unit,
    onStartSelecting: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onBatch: (BatchAction) -> Unit,
    onConfirmBatch: () -> Unit,
    onDismissBatch: () -> Unit,
    onSwipeToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    savedViewActions: SavedViewActions,
    timelineActions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    val selecting = state?.selection?.active == true
    // Esc / back leaves selection mode first, before leaving the page.
    BackHandler(enabled = selecting, onBack = onClearSelection)
    Box(
        modifier.onPreviewKeyEvent { event ->
            // Windows shortcuts of the list: Ctrl+A selects all, Delete asks to delete the selection.
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when {
                event.isCtrlPressed && event.key == Key.A -> {
                    onSelectAll()
                    true
                }

                selecting && event.key == Key.Delete -> {
                    onBatch(BatchAction.Delete)
                    true
                }

                else -> {
                    false
                }
            }
        },
    ) {
        TaskListContent(
            title = title,
            state = state,
            selectedId = selectedId,
            onAdd = onAdd,
            templateMenu = templateMenu,
            onToggle = onToggle,
            onOpen = onOpen,
            onFilter = onFilter,
            onView = onView,
            onFit = onFit,
            onCustomFieldFilters = onCustomFieldFilters,
            onGrouping = onGrouping,
            onCustomFieldGrouping = onCustomFieldGrouping,
            onLayout = onLayout,
            onMove = onMove,
            onPick = onPick,
            onStartSelecting = onStartSelecting,
            onSwipeToggle = onSwipeToggle,
            onDelete = onDelete,
            savedViewActions = savedViewActions,
            timelineActions = timelineActions,
            modifier = Modifier.fillMaxSize(),
        )
        if (state != null && selecting) {
            TaskSelectionBar(
                count = state.selection.count,
                today = state.today,
                projects = state.projects,
                onAction = onBatch,
                onSelectAll = onSelectAll,
                onClose = onClearSelection,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        val preview = state?.preview
        if (state != null && preview != null) {
            BatchPreviewDialog(preview, state.today, state.projects, onConfirmBatch, onDismissBatch)
        }
    }
}

@Composable
private fun TaskListContent(
    title: String,
    state: TasksUiState?,
    selectedId: String?,
    onAdd: (String) -> Unit,
    templateMenu: TemplateMenu,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    onFilter: (TaskFilter?) -> Unit,
    onView: (TaskView) -> Unit,
    onFit: (FitFilter) -> Unit,
    onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    onGrouping: (TaskGrouping) -> Unit,
    onCustomFieldGrouping: (String) -> Unit,
    onLayout: (TaskLayout) -> Unit,
    onMove: (Task, GroupKey) -> Unit,
    onPick: (Task) -> Unit,
    onStartSelecting: () -> Unit,
    onSwipeToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    savedViewActions: SavedViewActions,
    timelineActions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val header: @Composable () -> Unit = {
        ListHeader(
            title,
            state,
            onAdd,
            HeaderActions(
                onView,
                onFilter,
                onFit,
                onCustomFieldFilters,
                onGrouping,
                onCustomFieldGrouping,
                onLayout,
                onStartSelecting,
                templateMenu,
            ),
            savedViewActions,
        )
    }
    if (state != null && state.layout == TaskLayout.TIMELINE && !state.isEmpty) {
        Column(modifier) {
            Box(Modifier.padding(horizontal = spacing.pageHorizontal)) { header() }
            TaskTimelineView(
                state = state,
                selectedId = selectedId,
                actions = timelineActions,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        return
    }
    if (state != null && state.layout == TaskLayout.BOARD && !state.isEmpty) {
        Column(modifier) {
            Box(Modifier.padding(horizontal = spacing.pageHorizontal)) { header() }
            TaskBoard(
                state = state,
                selectedId = selectedId,
                actions = BoardActions(onToggle, onOpen, onPick, onDelete, onMove),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 80.dp),
            )
        }
        return
    }
    val swipeEnabled = AppTheme.platformStyle == PlatformStyle.MOBILE && state?.selection?.active != true
    val positive = AppTheme.semanticColors.positive
    val negative = AppTheme.semanticColors.negative
    LazyColumn(
        modifier = modifier,
        contentPadding =
            PaddingValues(
                start = spacing.pageHorizontal,
                end = spacing.pageHorizontal,
                bottom = 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item(key = "header") { header() }
        when {
            state == null -> {
                Unit
            }

            state.isEmpty -> {
                val text = if (state.hasTasks) Res.string.tasks_view_empty else Res.string.tasks_empty
                item(key = "empty") { EmptyState(stringResource(text)) }
            }

            else -> {
                state.groups.forEach { group ->
                    item(key = "section-${group.key}") {
                        SectionHeader(
                            text = groupTitle(group.key, state.projectNames, state.customFieldChoices),
                            color = groupColor(group.key),
                        )
                    }
                    items(group.tasks, key = { it.id }) { task ->
                        SwipeActionRow(
                            modifier = itemMotion(),
                            enabled = swipeEnabled,
                            start =
                                SwipeAction(
                                    icon = if (task.isCompleted) Icons.Rounded.Refresh else Icons.Rounded.Done,
                                    color = positive,
                                    onTrigger = { onSwipeToggle(task) },
                                ),
                            end = SwipeAction(Icons.Rounded.Delete, negative) { onDelete(task) },
                        ) {
                            TaskRow(
                                task = task,
                                today = state.today,
                                onToggle = { onToggle(task) },
                                onOpen = { onOpen(task) },
                                selected = task.id == selectedId,
                                selecting = state.selection.active,
                                picked = state.selection.isSelected(task.id),
                                onPick = { onPick(task) },
                                onDelete = { onDelete(task) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Callbacks of the header controls: view, filters, display and selection. */
private class HeaderActions(
    val onView: (TaskView) -> Unit,
    val onFilter: (TaskFilter?) -> Unit,
    val onFit: (FitFilter) -> Unit,
    val onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    val onGrouping: (TaskGrouping) -> Unit,
    val onCustomFieldGrouping: (String) -> Unit,
    val onLayout: (TaskLayout) -> Unit,
    val onStartSelecting: () -> Unit,
    val templateMenu: TemplateMenu,
)

@Composable
private fun ListHeader(
    title: String,
    state: TasksUiState?,
    onAdd: (String) -> Unit,
    actions: HeaderActions,
    savedViewActions: SavedViewActions,
) {
    Column {
        PageHeader(title = title) {
            FromTemplateButton(actions.templateMenu)
            // The timeline has no rows to pick, so no selection there.
            val canSelect = state != null && !state.isEmpty && state.layout != TaskLayout.TIMELINE
            if (canSelect && state?.selection?.active != true) {
                TextButton(onClick = actions.onStartSelecting) { Text(stringResource(Res.string.action_select)) }
            }
        }
        CaptureField(
            placeholder = stringResource(Res.string.tasks_new_placeholder),
            actionLabel = stringResource(Res.string.tasks_new),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax),
        )
        if (state != null && state.hasTasks) {
            SavedViewsRow(state.savedViews, state.activeSavedView, savedViewActions)
        }
        if (state != null && state.hasTasks) ViewRow(state.view, actions.onView)
        if (state != null) FilterRow(state, actions.onFilter)
        if (state != null) FitRow(state, actions.onFit)
        if (state != null) {
            CustomFieldFilterRow(state.customFieldChoices, state.customFieldFilters, actions.onCustomFieldFilters)
        }
        if (state != null && state.hasTasks) {
            DisplayRow(
                grouping = state.grouping,
                layout = state.layout,
                customFieldChoices = state.customFieldChoices,
                customFieldGroupingId = state.customFieldGroupingId,
                onGrouping = actions.onGrouping,
                onCustomFieldGrouping = actions.onCustomFieldGrouping,
                onLayout = actions.onLayout,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.cardGap))
    }
}

internal fun TaskSection.label(): StringResource =
    when (this) {
        TaskSection.OVERDUE -> Res.string.section_overdue
        TaskSection.TODAY -> Res.string.section_today
        TaskSection.ASAP -> Res.string.section_asap
        TaskSection.UPCOMING -> Res.string.section_upcoming
        TaskSection.NO_DATE -> Res.string.section_no_date
        TaskSection.COMPLETED -> Res.string.section_completed
    }

internal fun TaskView.label(): StringResource =
    when (this) {
        TaskView.ALL -> Res.string.view_all
        TaskView.READY -> Res.string.view_ready
        TaskView.WAITING -> Res.string.view_waiting
        TaskView.BLOCKED -> Res.string.view_blocked
    }

/** Views exclude each other, so they are segmented; the filters below narrow any of them. */
@Composable
private fun ViewRow(selected: TaskView, onView: (TaskView) -> Unit) {
    val views = TaskView.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax).padding(top = 8.dp)) {
        views.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onView(view) },
                shape = SegmentedButtonDefaults.itemShape(index, views.size),
                icon = {},
                label = { Text(stringResource(view.label()), maxLines = 1) },
            )
        }
    }
}

/** Project and tag filters, shown only when there is something to filter by. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRow(state: TasksUiState, onFilter: (TaskFilter?) -> Unit) {
    if (state.projects.isEmpty() && state.tags.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        FilterChip(
            selected = state.filter == null,
            onClick = { onFilter(null) },
            label = { Text(stringResource(Res.string.filter_all)) },
        )
        state.projects.forEach { project ->
            val filter = TaskFilter.ByProject(project.id)
            FilterChip(
                selected = state.filter == filter,
                onClick = { onFilter(if (state.filter == filter) null else filter) },
                label = { Text(project.name) },
                leadingIcon = { ColorDot(labelColor(project.color)) },
            )
        }
        state.tags.forEach { tag ->
            val filter = TaskFilter.ByTag(tag.id)
            FilterChip(
                selected = state.filter == filter,
                onClick = { onFilter(if (state.filter == filter) null else filter) },
                label = { Text("#${tag.name}") },
            )
        }
    }
}

/** Context and energy chips (spec §3 Context and Energy views), only for values some task has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FitRow(state: TasksUiState, onFit: (FitFilter) -> Unit) {
    if (state.contexts.isEmpty() && state.energies.isEmpty()) return
    val fit = state.fit
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        state.contexts.forEach { context ->
            FilterChip(
                selected = fit.context == context,
                onClick = { onFit(fit.copy(context = context.takeIf { fit.context != it })) },
                label = { Text(context.label()) },
            )
        }
        state.energies.forEach { energy ->
            FilterChip(
                selected = fit.energy == energy,
                onClick = { onFit(fit.copy(energy = energy.takeIf { fit.energy != it })) },
                label = { Text(energy.label()) },
            )
        }
    }
}

/** Custom field filters combine with each other and the other list filters. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFieldFilterRow(
    choices: List<TaskCustomFieldChoices>,
    selected: CustomFieldFilters,
    onFilter: (CustomFieldFilters) -> Unit,
) {
    if (choices.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        choices.forEach { choice ->
            val field = choice.field
            val selectedValue = selected.selected[field.id]
            val selectedOption = choice.options.firstOrNull { it.value == selectedValue }
            var expanded by rememberSaveable(field.id) { mutableStateOf(false) }
            Box {
                FilterChip(
                    selected = selectedOption != null,
                    onClick = { expanded = true },
                    label = {
                        Text(
                            if (selectedOption == null) {
                                field.name
                            } else {
                                "${field.name}: ${filterOptionLabel(field.kind, selectedOption)}"
                            },
                        )
                    },
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.custom_field_filter_all)) },
                        onClick = {
                            expanded = false
                            onFilter(selected.select(field.id, null))
                        },
                    )
                    choice.options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(filterOptionLabel(field.kind, option)) },
                            onClick = {
                                expanded = false
                                onFilter(selected.select(field.id, option.value))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun filterOptionLabel(
    kind: FieldKind,
    option: TaskCustomFieldOption,
): String =
    when {
        kind == FieldKind.BOOLEAN && option.value == FieldValues.TRUE -> {
            stringResource(Res.string.custom_field_filter_yes)
        }

        kind == FieldKind.BOOLEAN && option.value == FieldValues.FALSE -> {
            stringResource(Res.string.custom_field_filter_no)
        }

        else -> {
            option.label
        }
    }
