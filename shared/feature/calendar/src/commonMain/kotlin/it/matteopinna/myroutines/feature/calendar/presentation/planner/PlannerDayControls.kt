package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.presentation.TimeGrid
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_priorities
import org.jetbrains.compose.resources.stringResource

private val PRIORITY_PANE_WIDTH = 420.dp

/** Day navigation, profile, situation and summary, as siblings of the planner column. */
@Composable
internal fun PlannerDayControls(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    onEditAvailability: () -> Unit,
    onOpenRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
) {
    DayBar(current, viewModel::goToday, { viewModel.shiftDay(-1) }, { viewModel.shiftDay(1) })
    ProfileRow(current.profile, viewModel::setProfile, onEditAvailability = onEditAvailability)
    SituationRow(current.situation, viewModel::setSituation)
    Summary(
        current,
        onApply = viewModel::apply,
        onApplyReplanning = viewModel::applyReplanning,
        onDismissReplanning = viewModel::dismissReplanning,
        onSelectRoutineVariant = viewModel::selectRoutineVariant,
        onStartRoutine = { routineId, variant -> viewModel.startRoutine(routineId, variant, onOpenRun) },
        onResumeRun = onOpenRun,
        onOpenRoutines = onOpenRoutines,
    )
}

/** The timeline and the ranked tasks: side by side when wide, otherwise one at a time behind two chips. */
@Composable
internal fun ColumnScope.PlannerPanes(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    twoPanes: Boolean,
    showPriorities: Boolean,
    onShowPriorities: (Boolean) -> Unit,
    onItemClick: (CalendarItem) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    if (!twoPanes) PaneChips(showPriorities, onShowPriorities)
    val timeline: @Composable (Modifier) -> Unit = { paneModifier ->
        TimeGrid(
            days = listOf(current.day),
            // Commitments are changed from the Calendar only (ADR 0046): here they cannot be dragged.
            items = current.timeline.map { if (it.ref is ItemRef.Google) it.copy(editable = false) else it },
            today = current.today,
            now = current.now,
            onItemClick = onItemClick,
            onSlotClick = {},
            onDayClick = {},
            modifier = paneModifier,
            onItemMove = viewModel::moveItem,
        )
    }
    val late by viewModel.toReschedule.collectAsStateWithLifecycle()
    val priorities: @Composable (Modifier) -> Unit = { paneModifier ->
        PriorityList(current, late, onOpenTask, viewModel::toggleExcluded, paneModifier)
    }
    if (twoPanes) {
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
            timeline(Modifier.weight(1f).fillMaxHeight())
            priorities(Modifier.width(PRIORITY_PANE_WIDTH).fillMaxHeight().padding(start = AppTheme.spacing.cardGap))
        }
    } else if (showPriorities) {
        priorities(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
    } else {
        timeline(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
    }
}

@Composable
private fun PaneChips(
    showPriorities: Boolean,
    onShowPriorities: (Boolean) -> Unit,
) {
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

@Composable
private fun DayBar(
    state: PlannerUiState,
    onToday: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = onPrev) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        Text(
            state.day.longLabel(state.today),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}
