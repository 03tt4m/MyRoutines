package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.canBecomeTask
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_to_task
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalDateTime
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
    val questions = remember { GoogleEditorQuestions() }
    val current = draft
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
        val delete = { deleting = true }
        val save = {
            val ask = conflictConfirmationPolicy.requiresConfirmation(conflicts)
            if (ask) questions.confirming = true else askScopeOrSave()
        }
        GoogleEditorHeader(
            onClose = onClose,
            onDelete = delete.takeIf { editable && !viewModel.isNew },
            onSave = save.takeIf { editable },
            saveEnabled = current != null,
        )

        EventCalendarLine(
            newEvent = current.takeIf { viewModel.isNew },
            selectedNewCalendar = target.googleNewCalendar,
            onSwitchCalendar = onSwitchCalendar,
            event = event,
            editable = editable,
            calendars = calendars,
            targetCalendar = targetCalendar,
            onMove = viewModel::setTargetCalendar,
        )

        if (event?.projectReference != null) {
            ProjectSelector(projects, projectId, viewModel::setProject)
        }

        GoogleEventDetails(current, event, editable, conflicts, viewModel)

        ConvertButton(event) { viewModel.toTask(onClose) }
    }

    if (deleting) DeleteCommitmentDialog(guests, { deleting = false }) { viewModel.delete(onClose) }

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

@Composable
private fun GoogleEventDetails(
    current: CalendarEvent?,
    event: GoogleEvent?,
    editable: Boolean,
    conflicts: ConflictCheck,
    viewModel: GoogleEventEditorViewModel,
) {
    when {
        current == null -> Unit
        editable -> GoogleFields(current, event, conflicts, viewModel)
        event != null -> ReadOnlyCard(event, current, viewModel.today, viewModel)
    }
}

/** "Turn into a task", offered only where the commitment can become one (ADR 0046). */
@Composable
private fun ConvertButton(event: GoogleEvent?, onConvert: () -> Unit) {
    if (event?.canBecomeTask != true) return
    OutlinedButton(onClick = onConvert) { Text(stringResource(Res.string.google_to_task)) }
}
