package it.matteopinna.myroutines.sync.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.task_events_create
import it.matteopinna.myroutines.sync.resources.task_events_failed
import it.matteopinna.myroutines.sync.resources.task_events_fallback
import it.matteopinna.myroutines.sync.resources.task_events_hint
import it.matteopinna.myroutines.sync.resources.task_events_new_calendar
import it.matteopinna.myroutines.sync.resources.task_events_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Calendar used by activities with a scheduled day, unless a more specific destination applies. */
@Composable
internal fun TaskEventsSection(destinations: List<Google_calendar>) {
    val viewModel = koinViewModel<TaskEventsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val newTitle = stringResource(Res.string.task_events_new_calendar)
    val fallback = stringResource(Res.string.task_events_fallback)
    SettingsHeading(stringResource(Res.string.task_events_title))
    SectionCard {
        Hint(stringResource(Res.string.task_events_hint))
        CopyDestinationChips(destinations, state.calendarId, viewModel::setCalendar, noneLabel = fallback)
        if (state.calendarId.isBlank() && destinations.none { it.title == newTitle }) {
            OutlinedButton(onClick = { viewModel.createCalendar(newTitle) }) {
                Text(stringResource(Res.string.task_events_create, newTitle))
            }
        }
        if (state.failed) Hint(stringResource(Res.string.task_events_failed))
    }
}
