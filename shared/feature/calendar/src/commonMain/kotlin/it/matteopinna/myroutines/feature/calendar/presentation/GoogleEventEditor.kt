package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.editorMode
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.canBecomeTask
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_convert_guests
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_title
import it.matteopinna.myroutines.feature.calendar.resources.google_to_task
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Editor of a Google Calendar event (spec §8). Events the app may not change (read-only calendar, invited by
 * someone else, birthdays, hidden by privacy) open as a read-only card with a link to Google Calendar.
 */
@Composable
internal fun GoogleEventEditor(
    target: EditorTarget,
    onClose: () -> Unit,
    onSwitchCalendar: (calendarId: String?, typed: CalendarEvent) -> Unit,
    onPreview: (GridPreview?) -> Unit = {},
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
    ShowMessages(viewModel.messages)
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val conflictConfirmationPolicy by viewModel.conflictConfirmationPolicy.collectAsStateWithLifecycle()
    val questions = remember { GoogleEditorQuestions() }
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val mode = editorMode(target.encode(), viewModel.isNew, dirty, viewModel::discard, onClose)
    val current = draft
    AdoptCarriedDraft(current != null && viewModel.isNew, viewModel::update)
    ReportPreview(current, enabled = viewModel.isNew, onPreview = onPreview)
    val event = stored
    val editable = viewModel.isNew || event?.editable == true
    val guests = event?.guests ?: 0
    val saveOrAskGuests = { chosen: EditScope ->
        questions.scope = chosen
        if (guests > 0) questions.asking = GuestAction.SAVE else viewModel.save(chosen, onClose)
    }
    // As on Google Calendar: edits first, then on save the question of which events they go to.
    val askScopeOrSave = {
        val scopes = viewModel.seriesScopes()
        if (scopes == null) saveOrAskGuests(EditScope.THIS) else questions.choosing = scopes
    }
    val spacing = AppTheme.spacing
    var deleting by remember { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        val save = {
            val ask = conflictConfirmationPolicy.requiresConfirmation(conflicts)
            if (ask) questions.confirming = true else askScopeOrSave()
        }
        GoogleEditorHeader(
            onClose = mode.leave,
            onDelete = { deleting = true }.takeIf { editable && !viewModel.isNew },
            onEdit = mode.edit.takeIf { editable && !mode.editing && current != null },
            onSave = save.takeIf { mode.editing },
            saveEnabled = current != null,
        )

        EventCalendarLine(
            newEvent = current.takeIf { viewModel.isNew },
            selectedNewCalendar = target.googleNewCalendar,
            onSwitchCalendar = onSwitchCalendar,
            event = event,
            editable = editable && mode.editing,
            calendars = calendars,
            targetCalendar = targetCalendar,
            onMove = viewModel::setTargetCalendar,
        )

        if (mode.editing) {
            val calendarId = targetCalendar ?: target.googleNewCalendar
            current?.let { GoogleFields(it, event, conflicts, viewModel, calendarId) }
        } else {
            GoogleEventPage(current, event, editable, viewModel, onClose)
        }
    }

    if (deleting) GoogleDeleteDialog(guests, viewModel, onClose) { deleting = false }

    GoogleEditorDialogs(
        questions = questions,
        conflicts = conflicts,
        policy = conflictConfirmationPolicy,
        guests = guests,
        onConflictsAccepted = { askScopeOrSave() },
        onScope = { saveOrAskGuests(it) },
        onSave = { viewModel.save(it, onClose) },
        onDelete = { viewModel.delete(onClose) },
    )
}

/** Linking to a project, copying and turning into a task act at once, so they live on the page, not in the form. */
@Composable
private fun GoogleEventPage(
    current: CalendarEvent?,
    event: GoogleEvent?,
    editable: Boolean,
    viewModel: GoogleEventEditorViewModel,
    onClose: () -> Unit,
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val projectId by viewModel.projectId.collectAsStateWithLifecycle()
    event?.projectReference?.let { GoogleAttendanceChoice(it) }
    if (event?.projectReference != null) ProjectSelector(projects, projectId, viewModel::setProject)
    when {
        current == null -> Unit
        editable -> EventPage(current, viewModel.today, projectName = null)
        event != null -> ReadOnlyCard(event, current, viewModel.today, viewModel)
    }
    // The read-only card already carries its own copy buttons.
    if (editable && event != null && !event.masked) {
        CopyToAppButton(viewModel)
        if (event.projectReference != null) KeepUpdatedButton(viewModel)
    }
    ConvertButton(event) { viewModel.toTask(onClose) }
}

/** "Turn into a task", offered only where the commitment can become one (ADR 0046). With guests, asks first. */
@Composable
private fun ConvertButton(event: GoogleEvent?, onConvert: () -> Unit) {
    if (event?.canBecomeTask != true) return
    var asking by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { if (event.guests > 0) asking = true else onConvert() }) {
        Text(stringResource(Res.string.google_to_task))
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(pluralStringResource(Res.plurals.google_guests_title, event.guests, event.guests)) },
            text = { Text(stringResource(Res.string.google_convert_guests)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onConvert()
                }) { Text(stringResource(Res.string.google_to_task)) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}
