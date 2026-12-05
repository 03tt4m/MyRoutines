package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.event_all_day
import it.matteopinna.myroutines.feature.calendar.resources.event_end
import it.matteopinna.myroutines.feature.calendar.resources.event_location
import it.matteopinna.myroutines.feature.calendar.resources.event_notes
import it.matteopinna.myroutines.feature.calendar.resources.event_start
import it.matteopinna.myroutines.feature.calendar.resources.event_title
import it.matteopinna.myroutines.feature.calendar.resources.google_calendar_choice
import it.matteopinna.myroutines.feature.calendar.resources.google_copied_to_app
import it.matteopinna.myroutines.feature.calendar.resources.google_copy_to_app
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_delete
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_save
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_title
import it.matteopinna.myroutines.feature.calendar.resources.google_import_keep_updated
import it.matteopinna.myroutines.feature.calendar.resources.google_import_tracked
import it.matteopinna.myroutines.feature.calendar.resources.google_masked
import it.matteopinna.myroutines.feature.calendar.resources.google_occurrence
import it.matteopinna.myroutines.feature.calendar.resources.google_open
import it.matteopinna.myroutines.feature.calendar.resources.google_read_only
import it.matteopinna.myroutines.feature.calendar.resources.google_scope_once
import it.matteopinna.myroutines.feature.calendar.resources.google_scope_series
import it.matteopinna.myroutines.feature.calendar.resources.google_series_hint
import it.matteopinna.myroutines.feature.calendar.resources.google_series_rule_google
import it.matteopinna.myroutines.feature.calendar.resources.google_series_start_google
import it.matteopinna.myroutines.feature.calendar.resources.google_source
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import it.matteopinna.myroutines.feature.calendar.resources.local_calendar
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private enum class GuestAction { SAVE, DELETE }

/**
 * Editor of a Google Calendar event (spec §8). Events the app may not change (read-only calendar, invited by
 * someone else, birthdays, hidden by privacy) open as a read-only card with a link to Google Calendar.
 */
@Composable
internal fun GoogleEventEditor(
    target: EditorTarget,
    onClose: () -> Unit,
    onSwitchCalendar: (calendarId: String?, start: LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel =
        koinViewModel<GoogleEventEditorViewModel>(key = "google-editor-${target.encode()}") {
            parametersOf(target.googleEventId.orEmpty(), target.googleNewCalendar.orEmpty(), target.newStart)
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    val targetCalendar by viewModel.targetCalendar.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val projectId by viewModel.projectId.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val conflictConfirmationPolicy by viewModel.conflictConfirmationPolicy.collectAsStateWithLifecycle()
    var asking by remember { mutableStateOf<GuestAction?>(null) }
    var confirming by remember { mutableStateOf(false) }
    val current = draft
    val event = stored
    val editable = viewModel.isNew || event?.editable == true
    val guests = event?.guests ?: 0
    val saveOrAskGuests = { if (guests > 0) asking = GuestAction.SAVE else viewModel.save(onClose) }
    val spacing = AppTheme.spacing

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Row(Modifier.weight(1f)) {}
            if (editable && !viewModel.isNew) {
                IconButton(onClick = {
                    if (guests > 0) asking = GuestAction.DELETE else viewModel.delete(onClose)
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            if (editable) {
                Button(
                    onClick = {
                        if (conflictConfirmationPolicy.requiresConfirmation(conflicts)) {
                            confirming = true
                        } else {
                            saveOrAskGuests()
                        }
                    },
                    enabled = current != null,
                ) { Text(stringResource(Res.string.save)) }
            }
        }

        if (viewModel.isNew && current != null) {
            CalendarChoice(
                calendars = calendars,
                selected = target.googleNewCalendar,
                onSelect = { onSwitchCalendar(it, current.startDateTime()) },
            )
        } else if (event != null && editable && !event.occurrence && calendars.size > 1 &&
            calendars.any { it.id == event.calendar.id }
        ) {
            MoveChoice(calendars, targetCalendar ?: event.calendar.id, viewModel::setTargetCalendar)
        } else if (event != null) {
            SourceLine(event.calendar)
        }

        if (event?.projectReference != null) {
            ProjectSelector(projects, projectId, viewModel::setProject)
        }

        when {
            current == null -> {
                Unit
            }

            editable -> {
                GoogleFields(current, event, conflicts, viewModel)
            }

            event != null -> {
                ReadOnlyCard(event, current, viewModel.today, viewModel)
            }
        }
    }

    if (confirming) {
        ConflictConfirmDialog(conflicts, conflictConfirmationPolicy, onDismiss = { confirming = false }) {
            confirming = false
            saveOrAskGuests()
        }
    }

    asking?.let { action ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(pluralStringResource(Res.plurals.google_guests_title, guests, guests)) },
            text = {
                Text(
                    stringResource(
                        if (action ==
                            GuestAction.SAVE
                        ) {
                            Res.string.google_guests_save
                        } else {
                            Res.string.google_guests_delete
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    if (action == GuestAction.SAVE) viewModel.save(onClose) else viewModel.delete(onClose)
                }) { Text(stringResource(if (action == GuestAction.SAVE) Res.string.save else Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

@Composable
private fun GoogleFields(
    draft: CalendarEvent,
    event: GoogleEvent?,
    conflicts: ConflictCheck,
    viewModel: GoogleEventEditorViewModel,
) {
    OutlinedTextField(
        value = draft.title,
        onValueChange = { text -> viewModel.update { it.copy(title = text) } },
        label = { Text(stringResource(Res.string.event_title)) },
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    val wholeSeries by viewModel.wholeSeries.collectAsStateWithLifecycle()
    if (event?.occurrence == true) {
        EditorCard {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                FilterChip(
                    selected = !wholeSeries,
                    onClick = { viewModel.setWholeSeries(false) },
                    label = { Text(stringResource(Res.string.google_scope_once)) },
                )
                FilterChip(
                    selected = wholeSeries,
                    onClick = { viewModel.setWholeSeries(true) },
                    label = { Text(stringResource(Res.string.google_scope_series)) },
                )
            }
            Hint(
                stringResource(
                    when {
                        !wholeSeries -> Res.string.google_occurrence
                        event.seriesRecurrence == null -> Res.string.google_series_start_google
                        else -> Res.string.google_series_hint
                    },
                ),
            )
        }
    }
    if (!wholeSeries) {
        TimesCard(draft, viewModel)
    } else {
        TimesCard(
            draft,
            viewModel,
            series = true,
            seriesStartEditable = event?.seriesRecurrence != null,
        )
        SeriesRuleCard(draft, event, viewModel)
    }
    // A free time is a single day: for a whole series only the clash is shown.
    ConflictPanel(
        if (wholeSeries) conflicts.copy(alternatives = emptyList()) else conflicts,
        viewModel.today,
        onMove = viewModel::moveTo,
    )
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
    event?.link?.let { OpenInGoogle(it) }
    if (event != null && !event.masked) {
        CopyToAppButton(viewModel)
        if (event.projectReference != null) KeepUpdatedButton(viewModel)
    }
}

/** Step 22g: how the whole series repeats, when the app can show its rule. */
@Composable
private fun SeriesRuleCard(draft: CalendarEvent, event: GoogleEvent?, viewModel: GoogleEventEditorViewModel) {
    EditorCard {
        if (event?.seriesRecurrence == null) {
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
    }
}

/** Date and time of the event. On a whole series, changing the start date shifts every occurrence by that delta. */
@Composable
private fun TimesCard(
    draft: CalendarEvent,
    viewModel: GoogleEventEditorViewModel,
    series: Boolean = false,
    seriesStartEditable: Boolean = false,
) {
    EditorCard {
        if (!series) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.event_all_day),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = draft.allDay, onCheckedChange = viewModel::setAllDay)
            }
        }
        DateTimeRow(
            label = stringResource(Res.string.event_start),
            date = draft.startDate,
            time = draft.startTime,
            today = viewModel.today,
            dateEditable = !series || seriesStartEditable,
            onChange = if (series) viewModel::setSeriesStart else viewModel::setStart,
        )
        DateTimeRow(
            label = stringResource(Res.string.event_end),
            date = draft.endDate,
            time = draft.endTime,
            today = viewModel.today,
            dateEditable = !series,
            onChange = viewModel::setEnd,
        )
    }
}

@Composable
private fun ReadOnlyCard(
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
private fun CopyToAppButton(viewModel: GoogleEventEditorViewModel) {
    val copied by viewModel.copiedToApp.collectAsStateWithLifecycle()
    OutlinedButton(onClick = viewModel::copyToApp, enabled = !copied) {
        Text(stringResource(if (copied) Res.string.google_copied_to_app else Res.string.google_copy_to_app))
    }
}

@Composable
private fun KeepUpdatedButton(viewModel: GoogleEventEditorViewModel) {
    val tracked by viewModel.importedAndTracked.collectAsStateWithLifecycle()
    OutlinedButton(onClick = viewModel::importAndKeepUpdated, enabled = !tracked) {
        Text(stringResource(if (tracked) Res.string.google_import_tracked else Res.string.google_import_keep_updated))
    }
}

@Composable
private fun OpenInGoogle(link: String) {
    val uriHandler = LocalUriHandler.current
    OutlinedButton(onClick = { runCatching { uriHandler.openUri(link) } }) {
        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.google_open))
    }
}

@Composable
private fun SourceLine(calendar: GoogleCalendarRef) {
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

/**
 * Where a new event goes: the app's own calendar or one of the Google calendars the user lets the app write
 * to. Hidden when there is no such calendar. [selected] null means the app's calendar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarChoice(calendars: List<GoogleCalendarRef>, selected: String?, onSelect: (String?) -> Unit) {
    if (calendars.isEmpty()) return
    EditorCard {
        Text(stringResource(Res.string.google_calendar_choice), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilterChip(
                selected = selected == null,
                onClick = { if (selected != null) onSelect(null) },
                label = { Text(stringResource(Res.string.local_calendar)) },
            )
            calendars.forEach { calendar ->
                FilterChip(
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
private fun MoveChoice(calendars: List<GoogleCalendarRef>, selected: String, onSelect: (String) -> Unit) {
    EditorCard {
        Text(stringResource(Res.string.google_calendar_choice), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            calendars.forEach { calendar ->
                FilterChip(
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
private fun ColorDot(color: Int) {
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (color == 0) MaterialTheme.colorScheme.primary else Color(color)),
    )
}

internal fun CalendarEvent.startDateTime(): LocalDateTime = LocalDateTime(startDate, startTime ?: LocalTime(9, 0))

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

/** A whole series keeps repeating: turning it into a single event is done on Google. */
private val SERIES_FREQUENCIES = Frequency.entries - Frequency.NONE
