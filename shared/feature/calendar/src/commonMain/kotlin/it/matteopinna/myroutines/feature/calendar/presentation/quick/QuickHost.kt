package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel

private const val NEW_MINUTES = 60
private const val HOUR = 60

/** The card on screen and, for something that already exists, how to open its full page. */
private class QuickCard(
    val target: QuickTarget,
    val openFull: () -> Unit = {},
)

/** A tap on a free slot proposes an hour; a dragged range keeps its length. */
internal fun newTarget(start: LocalDateTime, end: LocalDateTime?): QuickTarget.New {
    val length =
        if (end == null || end.date != start.date) {
            NEW_MINUTES
        } else {
            end.time.minuteOfDay() - start.time.minuteOfDay()
        }
    return QuickTarget.New(start, length)
}

/** The quick card of a calendar: what opens it and what draws it. */
internal class QuickCards(
    private val viewModel: QuickViewModel,
    private val onOpenTask: () -> (String) -> Unit,
    private val onNewEvent: () -> (String?, CalendarEvent) -> Unit,
) {
    private var card by mutableStateOf<QuickCard?>(null)

    /** Shows the card for [item]; [openFull] is for what the card cannot edit. */
    fun open(item: CalendarItem, openFull: () -> Unit) {
        val target = item.quickTarget()
        if (target == null) openFull() else card = QuickCard(target, openFull)
    }

    fun create(start: LocalDateTime, end: LocalDateTime?) {
        card = QuickCard(newTarget(start, end))
    }

    @Composable
    fun Host(today: LocalDate?) {
        val shown = card ?: return
        if (today == null) return
        QuickDialog(
            target = shown.target,
            today = today,
            viewModel = viewModel,
            onMore = { draft ->
                card = null
                if (shown.target !is QuickTarget.New) shown.openFull() else draft?.let(::moreOfNew)
            },
            onClose = { card = null },
        )
    }

    /** "Altre opzioni" on something new: a task is created and opened, an event goes to its editor. */
    private fun moreOfNew(draft: QuickDraft) {
        if (draft.type == QuickType.TASK) {
            val at = draft.minute ?: 0
            val start = LocalDateTime(draft.day, LocalTime(at / HOUR, at % HOUR))
            viewModel.save(QuickTarget.New(start, draft.minutes), draft, onOpenTask())
        } else {
            val calendar = draft.calendarId.takeIf { draft.type == QuickType.EVENT }
            onNewEvent()(calendar, draft.toEvent(viewModel.zone))
        }
    }
}

@Composable
internal fun rememberQuickCards(
    onOpenTask: (String) -> Unit,
    onNewEvent: (String?, CalendarEvent) -> Unit,
): QuickCards {
    val viewModel = koinViewModel<QuickViewModel>()
    ShowMessages(viewModel.messages)
    val openTask by rememberUpdatedState(onOpenTask)
    val newEvent by rememberUpdatedState(onNewEvent)
    return remember(viewModel) { QuickCards(viewModel, { openTask }, { newEvent }) }
}
