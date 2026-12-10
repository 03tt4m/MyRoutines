package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.designsystem.component.EditorMode
import it.matteopinna.myroutines.designsystem.component.ItemCalendarPicker
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TwoColumnForm
import it.matteopinna.myroutines.designsystem.component.editorMode
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.resources.Res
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

/** An event: its page, and the form saved with "Salva". For a series it asks which occurrences change. */
@Composable
internal fun EventEditor(
    target: EditorTarget,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (calendarId: String?, typed: CalendarEvent) -> Unit,
    onPreview: (GridPreview?) -> Unit = {},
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
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val mode = editorMode(target.encode(), viewModel.isNew, dirty, viewModel::discard, onClose)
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
    var askingDelete by remember { mutableStateOf(false) }
    if (askingDelete) {
        DeleteEventDialog({ askingDelete = false }) { viewModel.delete(EditScope.ALL, onClose) }
    }
    val deleteEvent = {
        if (viewModel.isRecurring) pending = PendingAction.DELETE else askingDelete = true
    }
    val current = draft
    AdoptCarriedDraft(current != null && viewModel.isNew, viewModel::update)
    ReportPreview(current, enabled = viewModel.isNew, onPreview = onPreview)
    val spacing = AppTheme.spacing

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = LayoutWidths.contentMax + LayoutWidths.sideMax + spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        EventEditorHeader(
            mode = mode,
            canDelete = !viewModel.isNew,
            loaded = current != null,
            onDelete = deleteEvent,
            onSave = {
                val ask = conflictConfirmationPolicy.requiresConfirmation(conflicts)
                if (ask) confirming = true else saveOrAskScope()
            },
        )
        val lists = EditorLists(tasks, projects, projectId, googleCalendars)
        EditorBody(current, mode, viewModel, lists, target, prefill, onOpenTask, onSwitchCalendar)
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

/** What the form offers to pick from. */
internal class EditorLists(
    val tasks: List<TaskTarget>,
    val projects: List<ProjectCalendarProject>,
    val projectId: String?,
    val googleCalendars: List<GoogleCalendarRef>,
)

/** The form while editing, the page otherwise. */
@Composable
private fun EditorBody(
    current: CalendarEvent?,
    mode: EditorMode,
    viewModel: EventEditorViewModel,
    lists: EditorLists,
    target: EditorTarget,
    prefill: InboxDraft?,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (String?, CalendarEvent) -> Unit,
) {
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    if (current != null && mode.editing) {
        // A draft from the Inbox stays an internal event: the conversion can only be undone for those.
        if (viewModel.isNew && prefill == null) {
            CalendarChoice(lists.googleCalendars, selected = null) { onSwitchCalendar(it, current) }
        }
        TwoColumnForm(
            primary = { MainFields(current, viewModel, lists.tasks, conflicts, onOpenTask) },
            secondary = {
                DetailFields(current, viewModel)
                ProjectSelector(lists.projects, lists.projectId, viewModel::setProject)
            },
        )
    } else if (current != null) {
        EventPage(current, viewModel.today, lists.projects.firstOrNull { it.id == lists.projectId }?.title)
        EventPageActions(current, onOpenTask, viewModel::markGoalBlockDone)
        CopyCalendar(target.eventId)
    }
}
