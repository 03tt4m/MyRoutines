package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView

/** Everything the task list can ask for, so that its layouts receive one object instead of two dozen callbacks. */
internal class TaskListActions(
    val onAdd: (String) -> Unit,
    val onNew: () -> Unit,
    val onToggle: (Task) -> Unit,
    val onOpen: (Task) -> Unit,
    val onFilter: (TaskFilter?) -> Unit,
    val onView: (TaskView) -> Unit,
    val onFit: (FitFilter) -> Unit,
    val onSchedule: (ScheduleFilter) -> Unit,
    val onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    val onGrouping: (TaskGrouping) -> Unit,
    val onCustomFieldGrouping: (String) -> Unit,
    val onLayout: (TaskLayout) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
    val onPick: (Task) -> Unit,
    val onStartSelecting: () -> Unit,
    val onSelectAll: () -> Unit,
    val onClearSelection: () -> Unit,
    val onBatch: (BatchAction) -> Unit,
    val onConfirmBatch: () -> Unit,
    val onDismissBatch: () -> Unit,
    val onSwipeToggle: (Task) -> Unit,
    val onDelete: (Task) -> Unit,
    val savedViews: SavedViewActions,
    val timeline: TimelineActions,
)

/** The list's actions carried out by [viewModel]; [select] opens a task in the editor. */
internal fun taskListActions(
    viewModel: TasksViewModel,
    select: (String) -> Unit,
    onNew: () -> Unit,
    onDelete: (Task) -> Unit,
) = TaskListActions(
    onAdd = { viewModel.add(it) },
    onNew = onNew,
    onToggle = viewModel::toggleCompleted,
    onOpen = { select(it.id) },
    onFilter = viewModel::setFilter,
    onView = viewModel::setView,
    onFit = viewModel::setFit,
    onSchedule = viewModel::setSchedule,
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
    onDelete = onDelete,
    savedViews = SavedViewActions(viewModel::applySavedView, viewModel::saveCurrentView, viewModel::deleteSavedView),
    timeline =
        TimelineActions(
            onOpen = select,
            onShift = viewModel::shiftTimeline,
            onToday = viewModel::timelineToday,
            onDays = viewModel::setTimelineDays,
            onMoveDates = viewModel::shiftDates,
            onMove = viewModel::move,
        ),
)
