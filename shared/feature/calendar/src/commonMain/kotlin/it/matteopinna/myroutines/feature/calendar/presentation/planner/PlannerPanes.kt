package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.presentation.GridDrop
import it.matteopinna.myroutines.feature.calendar.presentation.TimeGrid
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_priorities
import it.matteopinna.myroutines.feature.calendar.resources.planner_view_grid
import it.matteopinna.myroutines.feature.calendar.resources.planner_view_list
import org.jetbrains.compose.resources.stringResource

private val SIDE_PANE_WIDTH = 420.dp
private const val MINUTES_PER_HOUR = 60

/** The timeline and the ranked tasks: side by side when wide, otherwise one at a time behind two chips. */
@Composable
internal fun ColumnScope.PlannerPanes(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    wide: Boolean,
    openTask: String?,
    taskPage: TaskPageSlot,
    onCloseTask: () -> Unit,
) {
    var showPriorities by rememberSaveable { mutableStateOf(false) }
    if (!wide) PaneChips(showPriorities) { showPriorities = it }
    val drop = remember { GridDrop() }
    // The grid is the default where it fits: tasks are dragged onto it.
    var gridView by rememberSaveable { mutableStateOf(wide) }
    val timeline: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(paneModifier) {
            ViewChips(gridView) { gridView = it }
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
            if (openTask == null) {
                priorities(side)
            } else {
                Column(side) {
                    TaskTimeButtons(openTask, viewModel, actions)
                    taskPage(openTask, onCloseTask, Modifier.fillMaxWidth().weight(1f))
                }
            }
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
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(!grid, { onGrid(false) }, { Text(stringResource(Res.string.planner_view_list)) })
        FilterChip(grid, { onGrid(true) }, { Text(stringResource(Res.string.planner_view_grid)) })
    }
}

@Composable
private fun PaneChips(showPriorities: Boolean, onShowPriorities: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(
            selected = !showPriorities,
            onClick = { onShowPriorities(false) },
            label = { Text(stringResource(Res.string.planner_tab_plan)) },
        )
        FilterChip(
            selected = showPriorities,
            onClick = { onShowPriorities(true) },
            label = { Text(stringResource(Res.string.planner_tab_priorities)) },
        )
    }
}
