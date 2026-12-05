package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_delete
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_save
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_title
import it.matteopinna.myroutines.feature.calendar.resources.google_series_mixed
import it.matteopinna.myroutines.feature.calendar.resources.save
import it.matteopinna.myroutines.feature.calendar.resources.scope_edit_title
import kotlinx.datetime.LocalDateTime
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
    var choosing by remember { mutableStateOf<List<EditScope>?>(null) }
    var scope by remember { mutableStateOf(EditScope.THIS) }
    val current = draft
    val event = stored
    val editable = viewModel.isNew || event?.editable == true
    val guests = event?.guests ?: 0
    val saveOrAskGuests = { chosen: EditScope ->
        scope = chosen
        if (guests > 0) asking = GuestAction.SAVE else viewModel.save(chosen, onClose)
    }
    // As on Google Calendar: edits first, then on save the question of which events they go to.
    val askScopeOrSave = {
        val scopes = viewModel.seriesScopes()
        if (scopes == null) saveOrAskGuests(EditScope.THIS) else choosing = scopes
    }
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
                            askScopeOrSave()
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
            askScopeOrSave()
        }
    }

    choosing?.let { scopes ->
        ScopeDialog(
            title = stringResource(Res.string.scope_edit_title),
            onDismiss = { choosing = null },
            scopes = scopes,
            noChoice = stringResource(Res.string.google_series_mixed),
        ) { chosen ->
            choosing = null
            saveOrAskGuests(chosen)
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
                    if (action == GuestAction.SAVE) viewModel.save(scope, onClose) else viewModel.delete(onClose)
                }) { Text(stringResource(if (action == GuestAction.SAVE) Res.string.save else Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}
