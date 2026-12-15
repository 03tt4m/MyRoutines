package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimelineRow
import it.matteopinna.myroutines.designsystem.component.TimelineSlot
import it.matteopinna.myroutines.designsystem.component.formatMinuteOfDay
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.today_agenda
import it.matteopinna.myroutines.feature.tasks.resources.today_all_day
import it.matteopinna.myroutines.feature.tasks.resources.today_empty
import it.matteopinna.myroutines.feature.tasks.resources.today_inbox_count
import it.matteopinna.myroutines.feature.tasks.resources.today_reschedule
import it.matteopinna.myroutines.feature.tasks.resources.today_timeline
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Today as a day schedule ("giornata a fascia oraria"): what is happening now, then every event, routine and
 * timed task in order of time, then the tasks without a time. Late tasks and Inbox sit beside it on a wide window.
 */
@Composable
fun TodayTimelineScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenInbox: () -> Unit,
    extraSlots: List<TimelineSlot>,
    modifier: Modifier = Modifier,
    now: @Composable () -> Unit = {},
    /** A way to look at the previous days, shown under what is happening now. */
    pastDays: @Composable () -> Unit = {},
    goals: @Composable () -> Unit = {},
) {
    val viewModel = koinViewModel<TodayViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    val current = state ?: return

    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var completedOpen by rememberSaveable { mutableStateOf(false) }

    val row: @Composable (Task, () -> Unit) -> Unit = { task, onTap ->
        TaskRow(
            task = task,
            today = current.today,
            onToggle = { viewModel.toggleCompleted(task) },
            onOpen = onTap,
            modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        )
    }
    val openRow: @Composable (Task) -> Unit = { task -> row(task) { onOpenTask(task.id) } }
    val timed = current.agenda.filter { it.plannedMinute != null && it.plannedDate == current.today }
    val untimed = current.agenda - timed.toSet()
    val taskSlots = timed.map { task -> taskSlot(task, current.today, onOpenTask, row) }
    val slots = (extraSlots + taskSlots).sortedBy { it.sortKey }
    // A second tap on the selected entry opens it where it lives.
    val tap: (TimelineSlot) -> Unit = { slot ->
        val summary = slot.summary
        if (summary != null && selected == slot.key) {
            selected = null
            summary.open()
        } else if (summary != null) {
            selected = slot.key
        }
    }

    val main: LazyListScope.() -> Unit = {
        item(key = "now") { now() }
        item(key = "past-days") { pastDays() }
        scheduleItems(slots, current.nowMinute, tap)
        untimedItems(current.toReschedule, untimed, slots.isEmpty(), openRow)
        completedItems(current.completed, completedOpen, { completedOpen = !completedOpen }, openRow)
    }
    val side: LazyListScope.() -> Unit = {
        if (current.inboxCount > 0) {
            item(key = "inbox") {
                TextButton(onClick = onOpenInbox) {
                    Text(stringResource(Res.string.today_inbox_count, current.inboxCount))
                }
            }
        }
        overdueItem(current, viewModel)
        item(key = "goals") { goals() }
    }
    val bar: @Composable () -> Unit = {
        NowBar(nowSchedule(slots, current.nowMinute)) { entry ->
            slots.firstOrNull { it.summary === entry }?.let(tap)
        }
    }
    val overview = slots.firstOrNull { it.key == selected }?.summary
    TimelineLayout(title, TimelineParts(bar, main, side, overview, { selected = null }), modifier)
}

private fun LazyListScope.scheduleItems(slots: List<TimelineSlot>, nowMinute: Int, onTap: (TimelineSlot) -> Unit) {
    if (slots.isEmpty()) return
    item(key = "schedule-header") { SectionHeader(stringResource(Res.string.today_timeline)) }
    val at = nowLineIndex(slots, nowMinute)
    slotRows(slots.take(at), onTap)
    item(key = "now-line") { NowLine(nowMinute) }
    slotRows(slots.drop(at), onTap)
}

private fun LazyListScope.slotRows(slots: List<TimelineSlot>, onTap: (TimelineSlot) -> Unit) {
    items(slots, key = { it.key }) { slot ->
        val minute = slot.minute
        val time =
            when {
                slot.allDay -> stringResource(Res.string.today_all_day)
                minute != null -> formatMinuteOfDay(minute)
                else -> ""
            }
        TimelineRow(time) {
            slot.content { onTap(slot) }
        }
    }
}

private fun LazyListScope.untimedItems(
    late: List<Task>,
    untimed: List<Task>,
    nothingScheduled: Boolean,
    row: @Composable (Task) -> Unit,
) {
    if (late.isNotEmpty()) {
        item(key = "reschedule-header") { SectionHeader(stringResource(Res.string.today_reschedule)) }
        items(late, key = { "reschedule-${it.id}" }) { row(it) }
    }
    if (untimed.isEmpty()) {
        if (late.isEmpty() &&
            nothingScheduled
        ) {
            item(key = "empty") { EmptyState(stringResource(Res.string.today_empty)) }
        }
    } else {
        item(key = "agenda") { SectionHeader(stringResource(Res.string.today_agenda)) }
        items(untimed, key = { it.id }) { row(it) }
    }
}

private fun LazyListScope.overdueItem(current: TodayUiState, viewModel: TodayViewModel) {
    if (current.overdueProposal.isEmpty()) return
    item(key = "overdue") {
        OverdueCard(
            count = current.overdueProposal.size,
            onMoveToday = { viewModel.moveOverdue(0) },
            onMoveTomorrow = { viewModel.moveOverdue(1) },
            onLater = viewModel::dismissOverdue,
            modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        )
    }
}
