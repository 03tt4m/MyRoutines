package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_all_day
import it.matteopinna.myroutines.feature.calendar.resources.event_end
import it.matteopinna.myroutines.feature.calendar.resources.event_location
import it.matteopinna.myroutines.feature.calendar.resources.event_notes
import it.matteopinna.myroutines.feature.calendar.resources.event_start
import it.matteopinna.myroutines.feature.calendar.resources.event_title
import it.matteopinna.myroutines.feature.calendar.resources.google_series_rule_google
import it.matteopinna.myroutines.feature.calendar.resources.google_series_save_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun GoogleFields(
    draft: CalendarEvent,
    event: GoogleEvent?,
    conflicts: ConflictCheck,
    viewModel: GoogleEventEditorViewModel,
    calendarId: String?,
) {
    OutlinedTextField(
        value = draft.title,
        onValueChange = { text -> viewModel.update { it.copy(title = text) } },
        label = { Text(stringResource(Res.string.event_title)) },
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    TimesCard(draft, viewModel)
    if (event?.occurrence == true) SeriesRuleCard(draft, event, viewModel)
    ConflictPanel(conflicts, viewModel.today, onMove = viewModel::moveTo)
    EditorCard {
        OutlinedTextField(
            value = draft.location,
            onValueChange = { text -> viewModel.update { it.copy(location = text) } },
            label = { Text(stringResource(Res.string.event_location)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = draft.notes,
        onValueChange = { text -> viewModel.update { it.copy(notes = text) } },
        label = { Text(stringResource(Res.string.event_notes)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    GoogleEventColorField(calendarId, draft.color, draft.labelId) { color, label ->
        viewModel.update { it.copy(color = color, labelId = label) }
    }
    event?.link?.let { OpenInGoogle(it) }
}

/** Step 22g: how the series repeats, when the app can show its rule. A new rule applies to the whole series. */
@Composable
private fun SeriesRuleCard(draft: CalendarEvent, event: GoogleEvent, viewModel: GoogleEventEditorViewModel) {
    EditorCard {
        if (event.seriesRecurrence == null) {
            Hint(stringResource(Res.string.google_series_rule_google))
        } else {
            RecurrenceFields(
                draft,
                viewModel.today,
                SERIES_FREQUENCIES,
                advancedGoogle = true,
                onChange = viewModel::update,
            )
        }
        Hint(stringResource(Res.string.google_series_save_hint))
    }
}

@Composable
private fun TimesCard(draft: CalendarEvent, viewModel: GoogleEventEditorViewModel) {
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.event_all_day),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = draft.allDay, onCheckedChange = viewModel::setAllDay)
        }
        DateTimeRow(
            label = stringResource(Res.string.event_start),
            date = draft.startDate,
            time = draft.startTime,
            today = viewModel.today,
            onChange = viewModel::setStart,
        )
        DateTimeRow(
            label = stringResource(Res.string.event_end),
            date = draft.endDate,
            time = draft.endTime,
            today = viewModel.today,
            onChange = viewModel::setEnd,
        )
    }
}

/** A whole series keeps repeating: turning it into a single event is done on Google. */
private val SERIES_FREQUENCIES = Frequency.entries - Frequency.NONE
