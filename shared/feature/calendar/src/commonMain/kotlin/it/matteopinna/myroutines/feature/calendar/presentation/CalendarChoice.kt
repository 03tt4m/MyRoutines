package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_all_day
import it.matteopinna.myroutines.feature.calendar.resources.google_copied_to_app
import it.matteopinna.myroutines.feature.calendar.resources.google_copy_to_app
import it.matteopinna.myroutines.feature.calendar.resources.google_import_keep_updated
import it.matteopinna.myroutines.feature.calendar.resources.google_import_tracked
import it.matteopinna.myroutines.feature.calendar.resources.google_masked
import it.matteopinna.myroutines.feature.calendar.resources.google_open
import it.matteopinna.myroutines.feature.calendar.resources.google_read_only
import it.matteopinna.myroutines.feature.calendar.resources.google_source
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_START_HOUR = 9

@Composable
internal fun ReadOnlyCard(
    event: GoogleEvent,
    draft: CalendarEvent,
    today: LocalDate,
    viewModel: GoogleEventEditorViewModel,
) {
    EditorCard {
        Text(
            draft.title.ifBlank { stringResource(Res.string.google_untitled) },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(whenText(draft, today), style = MaterialTheme.typography.bodyLarge)
        if (draft.location.isNotBlank()) Text(draft.location, style = MaterialTheme.typography.bodyMedium)
        if (draft.notes.isNotBlank()) Text(draft.notes, style = MaterialTheme.typography.bodyMedium)
        Hint(stringResource(if (event.masked) Res.string.google_masked else Res.string.google_read_only))
    }
    event.link?.let { OpenInGoogle(it) }
    if (!event.masked) {
        CopyToAppButton(viewModel)
        if (event.projectReference != null) KeepUpdatedButton(viewModel)
    }
}

@Composable
internal fun CopyToAppButton(viewModel: GoogleEventEditorViewModel) {
    val copied by viewModel.copiedToApp.collectAsStateWithLifecycle()
    OutlinedButton(onClick = viewModel::copyToApp, enabled = !copied) {
        Text(stringResource(if (copied) Res.string.google_copied_to_app else Res.string.google_copy_to_app))
    }
}

@Composable
internal fun KeepUpdatedButton(viewModel: GoogleEventEditorViewModel) {
    val tracked by viewModel.importedAndTracked.collectAsStateWithLifecycle()
    OutlinedButton(onClick = viewModel::importAndKeepUpdated, enabled = !tracked) {
        Text(stringResource(if (tracked) Res.string.google_import_tracked else Res.string.google_import_keep_updated))
    }
}

@Composable
internal fun OpenInGoogle(link: String) {
    val uriHandler = LocalUriHandler.current
    OutlinedButton(onClick = { runCatching { uriHandler.openUri(link) } }) {
        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.google_open))
    }
}

@Composable
internal fun SourceLine(calendar: GoogleCalendarRef) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ColorDot(calendar.color)
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(Res.string.google_source, calendar.title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The time of the form, kept when the new event moves to another calendar. */
internal fun CalendarEvent.newSlot(): NewSlot =
    NewSlot(startDateTime(), endTime?.let { LocalDateTime(endDate, it) })

internal fun CalendarEvent.startDateTime(): LocalDateTime =
    LocalDateTime(
        startDate,
        startTime ?: LocalTime(DEFAULT_START_HOUR, 0),
    )

@Composable
private fun whenText(event: CalendarEvent, today: LocalDate): String {
    val start = event.startTime
    val end = event.endTime
    val first = shortDateLabel(event.startDate, today)
    if (start == null || end == null) {
        return if (event.endDate == event.startDate) {
            "$first · ${stringResource(Res.string.event_all_day)}"
        } else {
            "$first – ${shortDateLabel(event.endDate, today)}"
        }
    }
    return "$first · ${timeRange(LocalDateTime(event.startDate, start), LocalDateTime(event.endDate, end))}"
}
