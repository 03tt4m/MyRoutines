package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.presentation.SavedPlaceField
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.quick_end
import it.matteopinna.myroutines.feature.calendar.resources.quick_start
import it.matteopinna.myroutines.feature.calendar.resources.quick_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val DAY_MINUTES = 24 * 60
private const val USUAL_MINUTES = 30

/** True when what is on the card has a length to set. */
private val QuickDraft.timed: Boolean
    get() = if (type == QuickType.TASK) kind == TaskKindChoice.TIMED else minute != null

/** Everything needs a name, a trip its two places, and anything with a length needs one above zero. */
internal fun QuickDraft.canSave(): Boolean {
    val named = if (type == QuickType.TRIP) from.isNotBlank() && place.isNotBlank() else title.isNotBlank()
    return named && (!timed || minutes > 0)
}

/** A new task has no page until it exists, so it needs a name first. */
internal fun QuickDraft.canOpenPage(creating: Boolean): Boolean =
    !(creating && type == QuickType.TASK && title.isBlank())

/** The few fields of the card, one under the other. */
@Composable
internal fun QuickFields(
    draft: QuickDraft,
    creating: Boolean,
    today: LocalDate,
    calendars: List<GoogleCalendarRef>,
    whereAt: (QuickDraft) -> String? = { null },
    onDraft: (QuickDraft) -> Unit,
) {
    val focus = remember { FocusRequester() }
    if (creating) TypeLine(draft.type) { onDraft(draft.copy(type = it, color = 0, labelId = null)) }
    if (draft.type == QuickType.TRIP) {
        // A trip is named after its places.
        DayLine(draft.day, today) { onDraft(draft.copy(day = it)) }
        TripLines(draft, creating, whereAt, onDraft)
        EventLines(draft, onDraft)
        return
    }
    OutlinedTextField(
        value = draft.title,
        onValueChange = { onDraft(draft.copy(title = it)) },
        label = { Text(stringResource(Res.string.quick_title)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
    if (creating) LaunchedEffect(Unit) { focus.requestFocus() }
    DayLine(draft.day, today) { onDraft(draft.copy(day = it)) }
    if (draft.type == QuickType.TASK) {
        TaskLines(draft, onDraft)
    } else {
        EventLines(draft, onDraft)
        CalendarLine(draft, calendars, withLocal = creating, onDraft)
        ColorLine(draft, onDraft)
    }
    SavedPlaceField(draft.place) { onDraft(draft.copy(place = it)) }
}

@Composable
private fun TaskLines(draft: QuickDraft, onDraft: (QuickDraft) -> Unit) {
    // A task with no day has no time either.
    if (draft.day != null) {
        TimeLine(stringResource(Res.string.quick_start), draft.minute) { onDraft(draft.copy(minute = it)) }
    }
    KindLine(draft.kind) { kind ->
        // A task that gets a length starts from a usable one.
        onDraft(draft.copy(kind = kind, minutes = draft.minutes.takeIf { it > 0 } ?: USUAL_MINUTES))
    }
    if (draft.timed) DurationLine(draft.minutes) { onDraft(draft.copy(minutes = it)) }
}

/** Start, end and the length they give. An all-day event has no times. */
@Composable
private fun EventLines(draft: QuickDraft, onDraft: (QuickDraft) -> Unit) {
    val start = draft.minute
    if (start != null) {
        TimeLine(stringResource(Res.string.quick_start), start) { onDraft(draft.copy(minute = it)) }
        TimeLine(stringResource(Res.string.quick_end), (start + draft.minutes) % DAY_MINUTES) {
            onDraft(draft.copy(minutes = lengthTo(start, it, draft.minutes)))
        }
        DurationBox(draft.minutes)
    }
}

/** The length that ends at [end]: an earlier hour is the day after, and whole days already there stay. */
internal fun lengthTo(start: Int, end: Int, before: Int): Int =
    before / DAY_MINUTES * DAY_MINUTES + (end - start).mod(DAY_MINUTES)
