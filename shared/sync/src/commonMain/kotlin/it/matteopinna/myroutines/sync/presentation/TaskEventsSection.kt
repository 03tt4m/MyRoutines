package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_travel_color
import it.matteopinna.myroutines.sync.resources.copy_travel_color_calendar
import it.matteopinna.myroutines.sync.resources.task_events_create
import it.matteopinna.myroutines.sync.resources.task_events_failed
import it.matteopinna.myroutines.sync.resources.task_events_hint
import it.matteopinna.myroutines.sync.resources.task_events_new_calendar
import it.matteopinna.myroutines.sync.resources.task_events_prefix
import it.matteopinna.myroutines.sync.resources.task_events_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The calendar, prefix and colour of the events that give the short tasks their time on Calendar. */
@Composable
internal fun TaskEventsSection(destinations: List<Google_calendar>) {
    val viewModel = koinViewModel<TaskEventsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val newTitle = stringResource(Res.string.task_events_new_calendar)
    Text(
        stringResource(Res.string.task_events_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SectionCard {
        Hint(stringResource(Res.string.task_events_hint))
        CopyDestinationChips(destinations, state.calendarId, viewModel::setCalendar)
        if (state.calendarId.isBlank() && destinations.none { it.title == newTitle }) {
            OutlinedButton(onClick = { viewModel.createCalendar(newTitle) }) {
                Text(stringResource(Res.string.task_events_create, newTitle))
            }
        }
        if (state.failed) Hint(stringResource(Res.string.task_events_failed))
        if (state.calendarId.isNotBlank()) {
            // Kept here while typing, so each letter does not wait for the store.
            var prefix by remember { mutableStateOf<String?>(null) }
            OutlinedTextField(
                value = prefix ?: state.prefix,
                onValueChange = {
                    prefix = it
                    viewModel.setPrefix(it)
                },
                label = { Text(stringResource(Res.string.task_events_prefix)) },
                singleLine = true,
            )
            TaskColorChips(state, viewModel::setColor)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskColorChips(state: TaskEventsState, onColor: (String) -> Unit) {
    Hint(stringResource(Res.string.copy_travel_color))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        ColorOption(stringResource(Res.string.copy_travel_color_calendar), null, state.color.isBlank()) { onColor("") }
        state.labels.forEach { label ->
            ColorOption(label.name, label.argb, state.color == label.value) { onColor(label.value) }
        }
        GoogleEventColors.all.forEach { color ->
            ColorOption(color.name, color.argb, state.color == color.id) { onColor(color.id) }
        }
    }
}

@Composable
private fun ColorOption(name: String, argb: Int?, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        shape = MaterialTheme.shapes.small,
        selected = selected,
        onClick = onClick,
        label = { Text(name) },
        leadingIcon = argb?.let { { Box(Modifier.size(12.dp).background(Color(it), CircleShape)) } },
    )
}
