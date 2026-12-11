package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_calendar_choice
import it.matteopinna.myroutines.feature.calendar.resources.google_calendar_none_writable
import it.matteopinna.myroutines.feature.calendar.resources.local_calendar
import org.jetbrains.compose.resources.stringResource

/**
 * Where a new event goes: the app's own calendar or one of the Google calendars the user lets the app write
 * to. With no such calendar, says how to allow one. [selected] null means the app's calendar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarChoice(calendars: List<GoogleCalendarRef>, selected: String?, onSelect: (String?) -> Unit) {
    if (calendars.isEmpty()) {
        // Without this the choice is simply missing, with no way to know why.
        Hint(stringResource(Res.string.google_calendar_none_writable))
        return
    }
    EditorCard {
        Text(stringResource(Res.string.google_calendar_choice), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == null,
                onClick = { if (selected != null) onSelect(null) },
                label = { Text(stringResource(Res.string.local_calendar)) },
            )
            calendars.forEach { calendar ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = selected == calendar.id,
                    onClick = { if (selected != calendar.id) onSelect(calendar.id) },
                    label = { Text(calendar.title) },
                    leadingIcon = { ColorDot(calendar.color) },
                )
            }
        }
    }
}

/** Which of the writable Google calendars an existing event belongs to; another choice moves it on save. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoveChoice(calendars: List<GoogleCalendarRef>, selected: String, onSelect: (String) -> Unit) {
    EditorCard {
        Text(stringResource(Res.string.google_calendar_choice), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            calendars.forEach { calendar ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = selected == calendar.id,
                    onClick = { onSelect(calendar.id) },
                    label = { Text(calendar.title) },
                    leadingIcon = { ColorDot(calendar.color) },
                )
            }
        }
    }
}

@Composable
internal fun ColorDot(color: Int) {
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (color == 0) MaterialTheme.colorScheme.primary else Color(color)),
    )
}
