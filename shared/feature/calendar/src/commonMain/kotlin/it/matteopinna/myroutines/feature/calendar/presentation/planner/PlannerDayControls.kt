package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_applied
import it.matteopinna.myroutines.feature.calendar.resources.planner_apply
import it.matteopinna.myroutines.feature.calendar.resources.planner_day_settings
import it.matteopinna.myroutines.feature.calendar.resources.planner_free
import it.matteopinna.myroutines.feature.calendar.resources.planner_hours_range
import it.matteopinna.myroutines.feature.calendar.resources.planner_past
import it.matteopinna.myroutines.feature.calendar.resources.planner_refresh
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_later
import org.jetbrains.compose.resources.stringResource

/** The day, its hours, the free time and "Metti nel calendario"; everything else is behind the gear. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlannerBar(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    /** The morning proposal is waiting: the same button, plus the way to put it aside. */
    proposing: Boolean,
    wide: Boolean,
    onEditHours: () -> Unit,
) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = AppTheme.spacing.item, vertical = AppTheme.spacing.tight),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        DaySwitch(current, viewModel)
        if (wide) {
            HoursButton(current, onEditHours)
            FreeTime(current)
            Row(Modifier.weight(1f), Arrangement.End, Alignment.CenterVertically) {
                ApplyButtons(current, viewModel, proposing)
                DayTools(viewModel, actions)
            }
        } else {
            // A phone: the hours and the main button share a line, the free time reads under them.
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                HoursButton(current, onEditHours)
                Row(verticalAlignment = Alignment.CenterVertically) { ApplyButtons(current, viewModel, proposing) }
            }
            FreeTime(current)
        }
    }
}

@Composable
private fun HoursButton(current: PlannerUiState, onEditHours: () -> Unit) {
    if (!current.canPlan) return
    TextButton(onClick = onEditHours) {
        val hours = current.availability
        Text(stringResource(Res.string.planner_hours_range, timeText(hours.start), timeText(hours.end)))
    }
}

@Composable
private fun FreeTime(current: PlannerUiState) {
    Text(
        if (current.canPlan) {
            stringResource(
                Res.string.planner_free,
                durationText(current.plan.freeMinutes),
                durationText(current.plan.plannedMinutes),
            )
        } else {
            stringResource(Res.string.planner_past)
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(horizontal = AppTheme.spacing.item, vertical = AppTheme.spacing.tight),
    )
}

@Composable
private fun ApplyButtons(current: PlannerUiState, viewModel: PlannerViewModel, proposing: Boolean) {
    if (proposing) {
        TextButton(onClick = viewModel::dismissMorningProposal) {
            Text(stringResource(Res.string.planner_replan_later))
        }
    }
    if (!current.canPlan) return
    Button(
        onClick = if (proposing) viewModel::applyMorningProposal else viewModel::apply,
        enabled = proposing || !current.saved,
    ) {
        val saved = current.saved && !proposing
        Text(stringResource(if (saved) Res.string.planner_applied else Res.string.planner_apply))
    }
}

/** Refresh and the settings of the day. */
@Composable
internal fun DayTools(viewModel: PlannerViewModel, actions: PlannerActions) {
    IconButton(onClick = viewModel::refresh) {
        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.planner_refresh))
    }
    IconButton(onClick = actions.openDaySettings) {
        Icon(Icons.Rounded.Settings, contentDescription = stringResource(Res.string.planner_day_settings))
    }
}

@Composable
private fun DaySwitch(current: PlannerUiState, viewModel: PlannerViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { viewModel.shiftDay(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        Text(current.day.longLabel(current.today), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        IconButton(onClick = { viewModel.shiftDay(1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        if (current.day != current.today) {
            TextButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
        }
    }
}
