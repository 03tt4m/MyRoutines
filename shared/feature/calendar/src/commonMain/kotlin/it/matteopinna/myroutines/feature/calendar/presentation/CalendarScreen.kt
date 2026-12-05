package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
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
    val newAt: (LocalDateTime?) -> Unit = { start ->
        // Never suggest/create an event at a time that has already passed today.
        val s = state
        val isPast = start != null && s != null && start.date == s.today && start.time < s.now.time
        if (!isPast) {
            inboxDraft = null
            editing =
                EditorTarget("", "", start?.toString().orEmpty()).encode()
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val sideEditor = maxWidth >= SIDE_EDITOR_FROM
        val startView = if (maxWidth >= WEEK_FROM) CalendarView.WEEK else CalendarView.THREE_DAYS
        LaunchedEffect(startView) { viewModel.setDefaultView(startView) }
        val target = editing?.let(EditorTarget::decode)
        val close = { editing = null }
        val switchCalendar: (String?, LocalDateTime) -> Unit = { calendarId, start ->
            editing =
                if (calendarId == null) {
                    EditorTarget("", "", start.toString())
                } else {
                    EditorTarget.newGoogle(calendarId, start.toString())
                }.encode()
        }
        val editor: @Composable (EditorTarget, Modifier) -> Unit = { shown, editorModifier ->
            if (shown.isGoogle) {
                GoogleEventEditor(shown, onClose = close, onSwitchCalendar = switchCalendar, modifier = editorModifier)
            } else {
                val prefill = inboxDraft.takeIf { shown.eventId.isEmpty() }
                EventEditor(
                    shown,
                    prefill = prefill,
                    onSaved = { id ->
                        if (prefill != null) {
                            inboxDraft = null
                            conversion.onSaved(prefill, id)
                        }
                    },
                    onClose = close,
                    onOpenTask = onOpenTask,
                    onSwitchCalendar = switchCalendar,
                    modifier = editorModifier,
                )
            }
        }

        if (target != null && !sideEditor) {
            BackHandler(onBack = close)
            editor(target, Modifier)
        } else {
            Row(Modifier.fillMaxSize()) {
                CalendarPane(
                    title = title,
                    state = state,
                    viewModel = viewModel,
                    onItemClick = openItem,
                    onNew = newAt,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                if (target != null) {
                    Box(Modifier.width(SIDE_EDITOR_WIDTH).fillMaxHeight()) { editor(target, Modifier) }
                }
            }
        }
    }
}
