package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.presentation.GridDrop
import it.matteopinna.myroutines.feature.calendar.presentation.TimeGrid
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_priorities
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_scheduled
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_to_place
import it.matteopinna.myroutines.feature.calendar.resources.planner_view_grid
import it.matteopinna.myroutines.feature.calendar.resources.planner_view_list
import org.jetbrains.compose.resources.stringResource

private val SIDE_PANE_WIDTH = 420.dp
private const val MINUTES_PER_HOUR = 60

/** The timeline and the ranked tasks: side by side when wide, otherwise one at a time behind two chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.PlannerPanes(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    wide: Boolean,
    // What takes the place of the ranked tasks beside the day: the quick card or the page of a task.
    beside: (@Composable (Modifier) -> Unit)?,
) {
    var showPriorities by rememberSaveable { mutableStateOf(false) }
    val drop = remember { GridDrop() }
    // The grid is the default where it fits: tasks are dragged onto it.
    var gridView by rememberSaveable { mutableStateOf(wide) }
    if (!wide) {
        FlowRow(
            Modifier.fillMaxWidth().padding(top = AppTheme.spacing.item),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            PaneChips(showPriorities, current.scheduledCount(), current.toPlaceCount()) { showPriorities = it }
            if (!showPriorities) ViewChips(gridView) { gridView = it }
        }
    }
    val timeline: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(paneModifier) {
            if (wide) ViewChips(gridView) { gridView = it }
            if (!gridView) {
                PlannerTimelineList(current, viewModel, actions, Modifier.fillMaxWidth().weight(1f))
                return@Column
            }
            UnplacedTray(current, drop, actions.openTask, viewModel.schedule::placeAt)
            TimeGrid(
                days = listOf(current.day),
                // Commitments are changed from the Calendar only (ADR 0046): here they cannot be dragged.
                items = current.timeline.map { if (it.ref is ItemRef.Google) it.copy(editable = false) else it },
                today = current.today,
                now = current.now,
                onItemClick = actions.openItem,
                onSlotClick = { actions.tapSlot(it.hour * MINUTES_PER_HOUR + it.minute) },
                onDayClick = {},
                modifier = Modifier.fillMaxWidth().weight(1f),
                onItemMove = viewModel::moveItem,
                onItemResize = viewModel::resizeItem,
                // Dragging over free time opens the same choice as a tap there: what to put at that time.
                onRangeCreate = { start, _ -> actions.tapSlot(start.hour * MINUTES_PER_HOUR + start.minute) },
                blocked = current.blocked,
                rest = current.rest?.ranges().orEmpty(),
                drop = drop,
            )
        }
    }
    val late by viewModel.toReschedule.collectAsStateWithLifecycle()
    val waiting by viewModel.waiting.collectAsStateWithLifecycle()
    val priorities: @Composable (Modifier) -> Unit = { paneModifier ->
        PriorityList(current, late, waiting, viewModel, actions, paneModifier)
    }
    if (wide) {
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
            timeline(Modifier.weight(1f).fillMaxHeight())
            val side = Modifier.width(SIDE_PANE_WIDTH).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)
            (beside ?: priorities)(side)
        }
    } else if (showPriorities) {
        priorities(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
    } else {
        timeline(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
    }
}

/** The day as a list (the default) or as the hour grid, where tasks can be dragged. */
@Composable
private fun ViewChips(grid: Boolean, onGrid: (Boolean) -> Unit) {
    SegmentedPills(
        options = listOf(stringResource(Res.string.planner_view_list), stringResource(Res.string.planner_view_grid)),
        selected = if (grid) 1 else 0,
        onSelected = { onGrid(it == 1) },
    )
}

@Composable
private fun PaneChips(
    showPriorities: Boolean,
    scheduled: Int,
    toPlace: Int,
    onShowPriorities: (Boolean) -> Unit,
) {
    // The two lists answer two questions: what is already fixed in the day, and what still has to fit.
    SegmentedPills(
        options =
            listOf(
                stringResource(Res.string.planner_tab_scheduled, scheduled),
                if (toPlace > 0) {
                    stringResource(Res.string.planner_tab_to_place, toPlace)
                } else {
                    stringResource(Res.string.planner_tab_priorities)
                },
            ),
        selected = if (showPriorities) 1 else 0,
        onSelected = { onShowPriorities(it == 1) },
    )
}
