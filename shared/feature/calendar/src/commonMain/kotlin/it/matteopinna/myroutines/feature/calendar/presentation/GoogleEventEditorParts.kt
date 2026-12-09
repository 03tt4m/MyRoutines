package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditButton
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_following_note
import it.matteopinna.myroutines.feature.calendar.resources.google_series_mixed
import it.matteopinna.myroutines.feature.calendar.resources.save
import it.matteopinna.myroutines.feature.calendar.resources.scope_edit_title
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

/** [onDelete] is null when there is nothing to delete; [onSave] is null when the event is read-only. */
@Composable
internal fun GoogleEditorHeader(
    onClose: () -> Unit,
    onDelete: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onSave: (() -> Unit)?,
    saveEnabled: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Row(Modifier.weight(1f)) {}
        if (onEdit != null) EditButton(onEdit)
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (onSave != null) {
            CancelButton(onClose)
            Button(onClick = onSave, enabled = saveEnabled) { Text(stringResource(Res.string.save)) }
        }
    }
}

/** An existing event can move to another calendar only as a whole, and only if its own calendar is writable. */
private fun GoogleEvent.canMove(
    editable: Boolean,
    calendars: List<GoogleCalendarRef>,
): Boolean = editable && !occurrence && calendars.size > 1 && calendars.any { it.id == calendar.id }

/**
 * Which calendar the event is in. A new event picks one; a stored event can move when its calendar allows it,
 * otherwise only the name of the calendar is shown.
 */
@Composable
internal fun EventCalendarLine(
    newEvent: CalendarEvent?,
    selectedNewCalendar: String?,
    onSwitchCalendar: (String?, NewSlot) -> Unit,
    event: GoogleEvent?,
    editable: Boolean,
    calendars: List<GoogleCalendarRef>,
    targetCalendar: String?,
    onMove: (String) -> Unit,
) {
    if (newEvent != null) {
        CalendarChoice(
            calendars = calendars,
            selected = selectedNewCalendar,
            onSelect = { onSwitchCalendar(it, newEvent.newSlot()) },
        )
    } else if (event != null && event.canMove(editable, calendars)) {
        MoveChoice(calendars, targetCalendar ?: event.calendar.id, onMove)
    } else if (event != null) {
        SourceLine(event.calendar)
    }
}

/** What the editor is currently asking before it saves or deletes, and the scope already chosen. */
internal class GoogleEditorQuestions {
    var asking by mutableStateOf<GuestAction?>(null)
    var confirming by mutableStateOf(false)
    var choosing by mutableStateOf<List<EditScope>?>(null)
    var scope by mutableStateOf(EditScope.THIS)
}

/** The questions asked before saving or deleting: conflicts, which events of a series, guests. */
@Composable
internal fun GoogleEditorDialogs(
    questions: GoogleEditorQuestions,
    conflicts: ConflictCheck,
    policy: ConflictConfirmationPolicy,
    guests: Int,
    onConflictsAccepted: () -> Unit,
    onScope: (EditScope) -> Unit,
    onSave: (EditScope) -> Unit,
    onDelete: () -> Unit,
) {
    if (questions.confirming) {
        ConflictConfirmDialog(conflicts, policy, onDismiss = { questions.confirming = false }) {
            questions.confirming = false
            onConflictsAccepted()
        }
    }
    questions.choosing?.let { scopes ->
        ScopeDialog(
            title = stringResource(Res.string.scope_edit_title),
            onDismiss = { questions.choosing = null },
            scopes = scopes,
            noChoice = stringResource(Res.string.google_series_mixed),
            followingNote = stringResource(Res.string.google_following_note),
        ) { chosen ->
            questions.choosing = null
            onScope(chosen)
        }
    }
    questions.asking?.let { action ->
        GuestsDialog(action, guests, onDismiss = { questions.asking = null }) {
            questions.asking = null
            if (action == GuestAction.SAVE) onSave(questions.scope) else onDelete()
        }
    }
}
