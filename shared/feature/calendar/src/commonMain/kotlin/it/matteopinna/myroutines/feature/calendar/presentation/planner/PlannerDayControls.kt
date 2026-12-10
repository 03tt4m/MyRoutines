package it.matteopinna.myroutines.feature.calendar.presentation.planner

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_day_settings
import it.matteopinna.myroutines.feature.calendar.resources.planner_refresh
import org.jetbrains.compose.resources.stringResource

/** One line: the day and the way to its settings; then what the plan says. */
@Composable
internal fun PlannerBar(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { viewModel.shiftDay(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        Text(
            current.day.longLabel(current.today),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        IconButton(onClick = { viewModel.shiftDay(1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        if (current.day != current.today) {
            TextButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
        }
        IconButton(onClick = viewModel::refresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.planner_refresh))
        }
        IconButton(onClick = actions.openDaySettings) {
            Icon(Icons.Rounded.Settings, contentDescription = stringResource(Res.string.planner_day_settings))
        }
    }
    Summary(
        current,
        onApply = viewModel::apply,
        onConfirmAll = viewModel.schedule::confirmAll,
        onApplyReplanning = viewModel.schedule::applyReplanning,
        onDismissReplanning = viewModel::dismissReplanning,
    )
    MoveSuggestions(current.moves, viewModel.schedule::move)
}
