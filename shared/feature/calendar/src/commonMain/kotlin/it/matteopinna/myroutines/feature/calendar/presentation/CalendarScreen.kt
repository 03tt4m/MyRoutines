package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

private val SIDE_EDITOR_FROM = 1000.dp

private val SIDE_EDITOR_WIDTH = 440.dp

private val PHONE_GRID_HEIGHT = 240.dp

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
) {
    val viewModel = koinViewModel<CalendarViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxDraft by rememberInboxDraft(conversion) { editing = EditorTarget("", "", "").encode() }

    val openItem: (CalendarItem) -> Unit = { item ->
        inboxDraft = null
        when (val ref = item.ref) {
            is ItemRef.Event -> editing = EditorTarget(ref.id, ref.occurrence.toString(), "").encode()
            is ItemRef.Task -> onOpenTask(ref.id)
            is ItemRef.Routine -> onOpenRoutines()
            is ItemRef.Activity -> onOpenActivity()
            is ItemRef.Google -> editing = EditorTarget.google(ref.id).encode()
        }
    }
    var preview by remember { mutableStateOf<GridPreview?>(null) }
    // Past times are allowed too: that is how something already done today gets written down.
    val newAt: (LocalDateTime?) -> Unit = { start ->
        inboxDraft = null
        editing = EditorTarget("", "", start?.toString().orEmpty()).encode()
    }
    val newRange: (LocalDateTime, LocalDateTime) -> Unit = { start, end ->
        inboxDraft = null
        editing = EditorTarget("", "", NewSlot(start, end).encode()).encode()
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val sideEditor = maxWidth >= SIDE_EDITOR_FROM
        val startView = if (maxWidth >= WEEK_FROM) CalendarView.WEEK else CalendarView.THREE_DAYS
        LaunchedEffect(startView) { viewModel.setDefaultView(startView) }
        val target = editing?.let(EditorTarget::decode)
        val close = { editing = null }
        val switchCalendar: (String?, NewSlot) -> Unit = { calendarId, slot ->
            editing =
                if (calendarId == null) {
                    EditorTarget("", "", slot.encode())
                } else {
                    EditorTarget.newGoogle(calendarId, slot.encode())
                }.encode()
        }
        val editor: @Composable (EditorTarget, Modifier) -> Unit = { shown, editorModifier ->
            val prefill = inboxDraft.takeIf { shown.eventId.isEmpty() }
            EditorHost(shown, prefill, close, onOpenTask, switchCalendar, { preview = it }, editorModifier) { id ->
                if (prefill != null) {
                    inboxDraft = null
                    conversion.onSaved(prefill, id)
                }
            }
        }

        val grid: @Composable (GridPreview?, Modifier) -> Unit = { ghost, gridModifier ->
            CalendarPane(
                title = title,
                state = state,
                viewModel = viewModel,
                onItemClick = openItem,
                onNew = newAt,
                onNewRange = newRange,
                preview = ghost,
                modifier = gridModifier,
            )
        }
        if (target != null && !sideEditor) {
            // Phone: the day grid with the live ghost block above, the event page below.
            BackHandler(onBack = close)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(PHONE_GRID_HEIGHT)) { grid(preview, Modifier.fillMaxSize()) }
                Box(Modifier.weight(1f).fillMaxWidth()) { editor(target, Modifier) }
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                grid(preview.takeIf { target != null }, Modifier.weight(1f).fillMaxHeight())
                if (target != null) {
                    Box(Modifier.width(SIDE_EDITOR_WIDTH).fillMaxHeight()) { editor(target, Modifier) }
                }
            }
        }
    }
}

/** The editor of the event or Google event the target names. */
@Composable
private fun EditorHost(
    shown: EditorTarget,
    prefill: InboxDraft?,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (String?, NewSlot) -> Unit,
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
