package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.ItemCalendarPicker
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TwoColumnForm
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.editor_google_calendar
import it.matteopinna.myroutines.feature.calendar.resources.editor_google_calendar_auto
import it.matteopinna.myroutines.feature.calendar.resources.save
import it.matteopinna.myroutines.feature.calendar.resources.scope_delete_title
import it.matteopinna.myroutines.feature.calendar.resources.scope_edit_title
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Event editor. Saved with "Salva"; for a series it asks which occurrences change. */
@Composable
internal fun EventEditor(
    target: EditorTarget,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (calendarId: String?, start: LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
    prefill: InboxDraft? = null,
    onSaved: (String) -> Unit = {},
) {
    val googleCalendars by koinInject<GoogleEventRepository>()
        .observeWritableCalendars()
        .collectAsStateWithLifecycle(emptyList())
    val viewModel =
        koinViewModel<EventEditorViewModel>(key = "event-editor-${target.encode()}-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(target.eventId, target.occurrence, target.newStart, prefill).toTypedArray())
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val projectId by viewModel.projectId.collectAsStateWithLifecycle()
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val conflictConfirmationPolicy by viewModel.conflictConfirmationPolicy.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var pending by remember { mutableStateOf<PendingAction?>(null) }
    var confirming by remember { mutableStateOf(false) }
    val save = { scope: EditScope ->
        viewModel.save(scope) { id ->
            onSaved(id)
            onClose()
        }
    }
    val saveOrAskScope = {
        if (viewModel.isRecurring) pending = PendingAction.SAVE else save(EditScope.ALL)
    }
    val current = draft
    val spacing = AppTheme.spacing

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = LayoutWidths.contentMax + LayoutWidths.sideMax + spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        val delete = {
            if (viewModel.isRecurring) pending = PendingAction.DELETE else viewModel.delete(EditScope.ALL, onClose)
        }
        EventEditorHeader(
            onClose = onClose,
            onDelete = delete.takeIf { !viewModel.isNew },
            saveEnabled = current != null,
            onSave = {
                if (conflictConfirmationPolicy.requiresConfirmation(conflicts)) {
                    confirming = true
                } else {
                    saveOrAskScope()
                }
            },
        )
        if (current != null) {
            // A draft from the Inbox stays an internal event: the conversion can only be undone for those.
            if (viewModel.isNew && prefill == null) {
                CalendarChoice(googleCalendars, selected = null) { onSwitchCalendar(it, current.startDateTime()) }
            }
            TwoColumnForm(
                primary = { MainFields(current, viewModel, tasks, conflicts, onOpenTask) },
                secondary = {
                    DetailFields(current, viewModel)
                    CopyCalendar(target.eventId)
                    ProjectSelector(projects, projectId, viewModel::setProject)
                },
            )
        }
    }

    if (confirming) {
        ConflictConfirmDialog(conflicts, conflictConfirmationPolicy, onDismiss = { confirming = false }) {
            confirming = false
            saveOrAskScope()
        }
    }

    pending?.let { action ->
        SeriesScopeDialog(action, onDismiss = { pending = null }) { scope ->
            pending = null
            if (action == PendingAction.SAVE) save(scope) else viewModel.delete(scope, onClose)
        }
    }
}

@Composable
private fun EventEditorHeader(
    onClose: () -> Unit,
    onDelete: (() -> Unit)?,
    saveEnabled: Boolean,
    onSave: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Row(Modifier.weight(1f)) {}
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
        Button(onClick = onSave, enabled = saveEnabled) { Text(stringResource(Res.string.save)) }
    }
}

/** Which events of a series a save or a delete applies to. */
@Composable
private fun SeriesScopeDialog(action: PendingAction, onDismiss: () -> Unit, onScope: (EditScope) -> Unit) {
    val title = if (action == PendingAction.SAVE) Res.string.scope_edit_title else Res.string.scope_delete_title
    ScopeDialog(title = stringResource(title), onDismiss = onDismiss, onScope = onScope)
}

@Composable
private fun CopyCalendar(eventId: String) {
    ItemCalendarPicker(
        eventId,
        koinInject(),
        stringResource(Res.string.editor_google_calendar),
        stringResource(Res.string.editor_google_calendar_auto),
    )
}
