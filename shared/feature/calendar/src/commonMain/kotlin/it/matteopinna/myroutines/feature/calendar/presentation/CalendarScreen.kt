package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.filters
import it.matteopinna.myroutines.feature.calendar.resources.filters_hide
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.new_event
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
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

@Composable
private fun CalendarPane(
    title: String,
    state: CalendarUiState?,
    viewModel: CalendarViewModel,
    onItemClick: (CalendarItem) -> Unit,
    onNew: (LocalDateTime?) -> Unit,
    modifier: Modifier,
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    Column(modifier.padding(horizontal = AppTheme.spacing.pageHorizontal)) {
        PageHeader(title = title) {
            FilledTonalButton(onClick = { onNew(null) }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.new_event), Modifier.padding(start = 8.dp))
            }
        }
        if (state != null) {
            Toolbar(state, viewModel, showFilters, onToggleFilters = { showFilters = !showFilters })
            if (showFilters) LayerFilters(state.hidden, viewModel::toggleLayer)
            val content = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)
            when (state.view) {
                CalendarView.DAY, CalendarView.THREE_DAYS, CalendarView.WEEK -> {
                    TimeGrid(
                        days = state.days,
                        items = state.items,
                        today = state.today,
                        now = state.now,
                        onItemClick = onItemClick,
                        onSlotClick = onNew,
                        onDayClick = viewModel::openDay,
                        modifier = content,
                        onItemMove = viewModel::moveItem,
                    )
                }

                CalendarView.MONTH -> {
                    MonthGrid(
                        days = state.days,
                        anchor = state.anchor,
                        items = state.items,
                        today = state.today,
                        onDayClick = viewModel::openDay,
                        onItemClick = onItemClick,
                        modifier = content,
                    )
                }

                CalendarView.AGENDA -> {
                    AgendaList(
                        days = state.days,
                        items = state.items,
                        today = state.today,
                        onItemClick = onItemClick,
                        modifier = content,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(
    state: CalendarUiState,
    viewModel: CalendarViewModel,
    showFilters: Boolean,
    onToggleFilters: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = { viewModel.shift(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        IconButton(onClick = { viewModel.shift(1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        Text(
            periodLabel(state.view, state.from, state.to, state.anchor),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        CalendarView.entries.forEach { view ->
            FilterChip(
                selected = view == state.view,
                onClick = { viewModel.selectView(view) },
                label = { Text(stringResource(view.label())) },
            )
        }
        TextButton(onClick = onToggleFilters) {
            Text(stringResource(if (showFilters) Res.string.filters_hide else Res.string.filters))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayerFilters(hidden: Set<CalendarLayer>, onToggle: (CalendarLayer) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        CalendarLayer.entries.forEach { layer ->
            FilterChip(
                selected = layer !in hidden,
                onClick = { onToggle(layer) },
                label = { Text(stringResource(layer.label())) },
            )
        }
    }
}
