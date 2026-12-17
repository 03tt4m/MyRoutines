package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.presentation.quick.rememberQuickCards
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

private val SIDE_EDITOR_FROM = 1000.dp

private val WEEK_FROM = 720.dp

/**
 * Internal calendar (spec §8): events, task blocks, deadlines, routines and what was actually done, in
 * day, three-day, week, month and agenda views. Wide window: the editor opens beside the calendar.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CalendarScreen(
    title: String,
    tasks: CalendarTaskSlots,
    onOpenRoutines: () -> Unit,
    onOpenActivity: () -> Unit,
    modifier: Modifier = Modifier,
    conversion: InboxConversion = InboxConversion(),
    /** An item asked for from another page, shown as if it had been tapped here. */
    openRef: ItemRef? = null,
    onOpened: () -> Unit = {},
    /** A day asked for from another page (Today's past days), shown in the day view. */
    openDay: LocalDate? = null,
    onDayOpened: () -> Unit = {},
) {
    val viewModel = koinViewModel<CalendarViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    MessagesAndDay(viewModel, openDay, onDayOpened)
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxDraft by rememberInboxDraft(conversion) { editing = EditorTarget("", "", "").encode() }
    var reserved by remember { mutableStateOf<CalendarItem?>(null) }
    val usual = defaultGoogleCalendar()
    // Opening the editor from anywhere closes the quick card.
    var quickClose by remember { mutableStateOf({}) }
    val carried = remember { CarriedDraft() }
    var preview by remember { mutableStateOf<GridPreview?>(null) }
    val task = rememberCalendarTaskState()
    OpenAsked(openRef) { target ->
        viewModel.goToday()
        quickClose()
        editing = target
        onOpened()
    }
    val openers =
        EditorOpeners(
            carried = carried,
            beforeOpening = {
                inboxDraft = null
                quickClose()
            },
            edit = { editing = it },
            reserve = { reserved = it },
            outside = { it.openOutside(task.open, onOpenRoutines, onOpenActivity) },
        )
    // A tap shows the small card; what it cannot edit opens the page as before.
    val quick = rememberQuickCards(task.open, openers::switchCalendar, task.delete)
    SideEffect { quickClose = quick::close }
    quick.Follow(state?.items.orEmpty())

    BoxWithConstraints(modifier.fillMaxSize()) {
        val sideEditor = maxWidth >= SIDE_EDITOR_FROM
        StartView(maxWidth >= WEEK_FROM, viewModel)
        val target = editing?.let(EditorTarget::decode)
        val close = { editing = null }
        val editor: @Composable (EditorTarget, Modifier) -> Unit = { shown, editorModifier ->
            val prefill = inboxDraft.takeIf { shown.eventId.isEmpty() }
            val converted = { id: String ->
                prefill?.let { conversion.onSaved(it, id).also { inboxDraft = null } } ?: Unit
            }
            EditorHost(
                shown,
                carried,
                prefill,
                close,
                task.open,
                openers::switchCalendar,
                { preview = it },
                editorModifier,
                converted,
            )
        }

        val clicks = gridClicks(quick, openers::full) { openers.newEvent(usual) }
        val shownEditor: (@Composable (Modifier) -> Unit)? = target?.let { shown -> { editor(shown, it) } }
        CalendarDialogs(reserved, viewModel) { reserved = null }
        // Over an open editor the card stays a dialog, so what is being written there is not lost.
        if (!sideEditor || target != null) quick.Dialog(state?.today)
        if (shownEditor != null && !sideEditor) {
            BackHandler(onBack = close)
            shownEditor(Modifier)
        } else {
            Beside(shownEditor, quick.takeIf { sideEditor }, state?.today, task.open) { paneModifier ->
                CalendarPane(
                    title = title,
                    state = state,
                    viewModel = viewModel,
                    onItemClick = clicks.onItem,
                    onNew = clicks.onNew,
                    onNewRange = clicks.onRange,
                    preview = if (target != null) preview else quick.preview,
                    modifier = paneModifier,
                )
            }
        }
        CalendarTaskLayer(task, tasks, quick::close)
    }
}

/** The snackbar messages, and the day another page asked for (opened once, then reported as opened). */
@Composable
private fun MessagesAndDay(viewModel: CalendarViewModel, day: LocalDate?, opened: () -> Unit) {
    ShowMessages(viewModel.messages)
    LaunchedEffect(day) {
        viewModel.openDay(day ?: return@LaunchedEffect)
        opened()
    }
}

/** An item another page asked for, opened once in the editor. */
@Composable
private fun OpenAsked(ref: ItemRef?, open: (String) -> Unit) {
    LaunchedEffect(ref) { open(ref?.editorTarget() ?: return@LaunchedEffect) }
}
