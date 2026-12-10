package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

private val SIDE_EDITOR_FROM = 1000.dp

private val SIDE_EDITOR_WIDTH = 440.dp

private val WEEK_FROM = 720.dp

/**
 * Internal calendar (spec §8): events, task blocks, deadlines, routines and what was actually done, in
 * day, three-day, week, month and agenda views. Wide window: the editor opens beside the calendar.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CalendarScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenActivity: () -> Unit,
    modifier: Modifier = Modifier,
    conversion: InboxConversion = InboxConversion(),
    /** An item asked for from another page, shown as if it had been tapped here. */
    openRef: ItemRef? = null,
    onOpened: () -> Unit = {},
) {
    val viewModel = koinViewModel<CalendarViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxDraft by rememberInboxDraft(conversion) { editing = EditorTarget("", "", "").encode() }

    var reserved by remember { mutableStateOf<CalendarItem?>(null) }
    val primary = primaryGoogleCalendar()
    val carried = remember { CarriedDraft() }
    LaunchedEffect(openRef) {
        val target = openRef?.editorTarget() ?: return@LaunchedEffect
        viewModel.goToday()
        editing = target
        onOpened()
    }
    val openFull: (CalendarItem) -> Unit = { item ->
        inboxDraft = null
        when (val ref = item.ref) {
            is ItemRef.Event -> editing = EditorTarget(ref.id, ref.occurrence.toString(), "").encode()
            is ItemRef.Task -> onOpenTask(ref.id)
            is ItemRef.Routine -> onOpenRoutines()
            is ItemRef.Activity -> onOpenActivity()
            is ItemRef.Google -> editing = EditorTarget.google(ref.id).encode()
            is ItemRef.Reserved -> reserved = item
        }
    }
    var preview by remember { mutableStateOf<GridPreview?>(null) }
    val newEvent = {
        inboxDraft = null
        editing = newEventTarget(primary, "")
    }
    val switchCalendar: (String?, CalendarEvent) -> Unit = { calendarId, typed ->
        inboxDraft = null
        carried.event = typed
        editing = newEventTarget(calendarId, typed.newSlot().encode())
    }
    // A tap shows the small card; what it cannot edit opens the page as before.
    val quick = rememberQuickCards(onOpenTask, switchCalendar)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val sideEditor = maxWidth >= SIDE_EDITOR_FROM
        val startView = if (maxWidth >= WEEK_FROM) CalendarView.WEEK else CalendarView.THREE_DAYS
        LaunchedEffect(startView) { viewModel.setDefaultView(startView) }
        val target = editing?.let(EditorTarget::decode)
        val close = { editing = null }
        val editor: @Composable (EditorTarget, Modifier) -> Unit = { shown, editorModifier ->
            val prefill = inboxDraft.takeIf { shown.eventId.isEmpty() }
            CompositionLocalProvider(LocalCarriedDraft provides carried) {
                EditorHost(shown, prefill, close, onOpenTask, switchCalendar, { preview = it }, editorModifier) { id ->
                    if (prefill != null) {
                        inboxDraft = null
                        conversion.onSaved(prefill, id)
                    }
                }
            }
        }

        reserved?.let { ReservedHost(it, viewModel) { reserved = null } }
        quick.Host(state?.today)
        if (target != null && !sideEditor) {
            BackHandler(onBack = close)
            editor(target, Modifier)
        } else {
            Row(Modifier.fillMaxSize()) {
                CalendarPane(
                    title = title,
                    state = state,
                    viewModel = viewModel,
                    onItemClick = { item -> quick.open(item) { openFull(item) } },
                    onNew = { start -> if (start == null) newEvent() else quick.create(start, null) },
                    onNewRange = quick::create,
                    preview = preview.takeIf { target != null },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                if (target != null) {
                    Box(Modifier.width(SIDE_EDITOR_WIDTH).fillMaxHeight()) { editor(target, Modifier) }
                }
            }
        }
    }
}

/** The dialog of a kept-free time the user tapped. */
@Composable
private fun ReservedHost(item: CalendarItem, viewModel: CalendarViewModel, onClose: () -> Unit) {
    val ref = item.ref as? ItemRef.Reserved ?: return
    ReservedDialog(
        name = item.title.takeIf { it != item.location }.orEmpty(),
        location = item.location,
        onDismiss = onClose,
        onSave = { name, place ->
            viewModel.saveReserved(ref, name, place, remove = false)
            onClose()
        },
        onFree = {
            viewModel.saveReserved(ref, "", "", remove = true)
            onClose()
        },
    )
}

/** The editor of the event or Google event the target names. */
@Composable
private fun EditorHost(
    shown: EditorTarget,
    prefill: InboxDraft?,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (String?, CalendarEvent) -> Unit,
    onPreview: (GridPreview?) -> Unit,
    modifier: Modifier,
    onSaved: (String) -> Unit,
) {
    if (shown.isGoogle) {
        GoogleEventEditor(shown, onClose, onSwitchCalendar, onPreview, modifier)
    } else {
        EventEditor(
            shown,
            onClose = onClose,
            onOpenTask = onOpenTask,
            onSwitchCalendar = onSwitchCalendar,
            onPreview = onPreview,
            modifier = modifier,
            prefill = prefill,
            onSaved = onSaved,
        )
    }
}
