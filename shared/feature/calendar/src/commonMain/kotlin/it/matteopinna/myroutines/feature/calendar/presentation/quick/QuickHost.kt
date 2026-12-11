package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.presentation.GridPreview
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesQuestion
import it.matteopinna.myroutines.feature.calendar.presentation.toPreview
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

/** What the dialog and the side panel draw and can do. */
internal class QuickCardState(
    val draft: QuickDraft,
    val creating: Boolean,
    val onSave: () -> Unit,
    val onMore: () -> Unit,
    val onClose: () -> Unit,
    val onUnschedule: (() -> Unit)? = null,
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

/** The quick card of a calendar: what opens it, what it holds and what draws it. */
internal class QuickCards(
    private val viewModel: QuickViewModel,
    private val onOpenTask: () -> (String) -> Unit,
    private val onNewEvent: () -> (String?, CalendarEvent) -> Unit,
) {
    private var card by mutableStateOf<QuickCard?>(null)
    private var draft by mutableStateOf<QuickDraft?>(null)

    /** Where the item of the card was on the grid, to notice when it is dragged or resized there. */
    private var seen: Pair<LocalDateTime, LocalDateTime>? = null

    val isOpen: Boolean get() = card != null

    /** The task on the card, when it holds one that exists. */
    val taskId: String? get() = (card?.target as? QuickTarget.Task)?.id

    /** Where something new would sit, drawn on the grid. */
    val preview: GridPreview?
        get() = draft?.takeIf { card?.target is QuickTarget.New }?.let { it.toEvent(viewModel.zone).toPreview() }

    fun withTask(item: CalendarItem, then: (CalendarItem) -> Unit) = viewModel.series.withTask(item, then)

    /** Shows the card for [item]; [openFull] is for what the card cannot edit. */
    fun open(item: CalendarItem, openFull: () -> Unit) {
        val target = item.quickTarget() ?: return open(null, openFull)
        if (target == card?.target) return
        open(target, openFull)
        seen = item.start to item.end
    }

    /** Shows the card for [target]; with none, or with something it cannot edit, the full page opens. */
    fun open(target: QuickTarget?, openFull: () -> Unit) {
        if (target != null && target == card?.target) return
        close()
        if (target == null) return openFull()
        card = QuickCard(target, openFull)
    }

    /** A second range drawn on the grid moves what is being written instead of starting over. */
    fun create(start: LocalDateTime, end: LocalDateTime?) {
        if (card?.target !is QuickTarget.New) draft = null
        card = QuickCard(newTarget(start, end))
    }

    fun close() {
        card = null
        draft = null
        seen = null
    }

    /** Fills the card, and follows its item when it is moved on the grid while the card is open. */
    @Composable
    fun Follow(items: List<CalendarItem>) {
        val shown = card ?: return
        val at = items.firstOrNull { it.quickTarget() == shown.target }?.let { it.start to it.end }
        LaunchedEffect(shown) { load(shown) }
        LaunchedEffect(shown, at) {
            if (at != null && at != seen) {
                seen = at
                load(shown)
            }
        }
    }

    private suspend fun load(shown: QuickCard) {
        val loaded = viewModel.load(shown.target)
        if (card !== shown) return
        val held = draft
        if (loaded != null) {
            draft = held?.timedLike(loaded, shown.target !is QuickTarget.New) ?: loaded
        } else {
            close()
            if (held == null) shown.openFull()
        }
    }

    @Composable
    fun Dialog(today: LocalDate?) {
        val state = state() ?: return
        if (today == null) return
        QuickDialog(state) { Fields(state, today) }
    }

    @Composable
    fun Panel(today: LocalDate?, modifier: Modifier) {
        val state = state() ?: return
        if (today == null) return
        QuickPanel(state, modifier) { Fields(state, today) }
    }

    @Composable
    private fun Fields(state: QuickCardState, today: LocalDate) {
        val calendars by viewModel.writableCalendars.collectAsStateWithLifecycle(emptyList())
        QuickFields(state.draft, state.creating, today, calendars) { draft = it }
    }

    private fun state(): QuickCardState? {
        val shown = card ?: return null
        val held = draft ?: return null
        return QuickCardState(
            draft = held,
            creating = shown.target is QuickTarget.New,
            onSave = {
                viewModel.save(shown.target, held)
                close()
            },
            onMore = {
                close()
                if (shown.target is QuickTarget.New) moreOfNew(held) else shown.openFull()
            },
            onClose = ::close,
            onUnschedule =
                (shown.target as? QuickTarget.Task)?.let { task ->
                    {
                        viewModel.unschedule(task.id)
                        close()
                    }
                },
        )
    }

    /** "Altre opzioni" on something new: a task is created and opened, an event goes to its editor. */
    private fun moreOfNew(draft: QuickDraft) {
        if (draft.type == QuickType.TASK) {
            val at = draft.minute ?: 0
            val start = LocalDateTime(draft.day ?: return, LocalTime(at / HOUR, at % HOUR))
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
    SeriesQuestion(viewModel.series)
    val openTask by rememberUpdatedState(onOpenTask)
    val newEvent by rememberUpdatedState(onNewEvent)
    return remember(viewModel) { QuickCards(viewModel, { openTask }, { newEvent }) }
}
