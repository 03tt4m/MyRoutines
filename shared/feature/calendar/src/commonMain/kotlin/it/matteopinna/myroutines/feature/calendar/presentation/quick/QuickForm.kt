package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.quick_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** True when what is on the card has a length to set. */
private val QuickDraft.timed: Boolean
    get() = if (type == QuickType.TASK) kind == TaskKindChoice.TIMED else minute != null

/** A new item needs a name; anything with a length needs one above zero. */
internal fun QuickDraft.canSave(creating: Boolean): Boolean =
    (!creating || title.isNotBlank()) && (!timed || minutes > 0)

/** A new task has no page until it exists, so it needs a name first. */
internal fun QuickDraft.canOpenPage(creating: Boolean): Boolean =
    !(creating && type == QuickType.TASK && title.isBlank())

/** The few fields of the card, one under the other. */
@Composable
internal fun QuickFields(
    draft: QuickDraft,
    creating: Boolean,
    today: LocalDate,
    viewModel: QuickViewModel,
    onDraft: (QuickDraft) -> Unit,
) {
    val calendars by viewModel.writableCalendars.collectAsStateWithLifecycle(emptyList())
    val focus = remember { FocusRequester() }
    if (creating) {
        TypeLine(draft.type) { onDraft(draft.copy(type = it, color = 0, labelId = null)) }
        OutlinedTextField(
            value = draft.title,
            onValueChange = { onDraft(draft.copy(title = it)) },
            label = { Text(stringResource(Res.string.quick_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
    DayLine(draft.day, today) { onDraft(draft.copy(day = it)) }
    val task = draft.type == QuickType.TASK
    // An all-day event has no time to move.
    if (task || draft.minute != null) StartLine(draft.minute) { onDraft(draft.copy(minute = it)) }
    if (task) {
        KindLine(draft.kind) { kind ->
            // A task that gets a length starts from a usable one.
            onDraft(draft.copy(kind = kind, minutes = draft.minutes.takeIf { it > 0 } ?: STEP_MINUTES))
        }
    }
    if (draft.timed) DurationLine(draft.minutes) { onDraft(draft.copy(minutes = it)) }
    if (!task) CalendarLines(draft, calendars, withLocal = creating, onDraft)
}
