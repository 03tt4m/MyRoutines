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
    goals: @Composable () -> Unit = {},
) {
    val viewModel = koinViewModel<TodayViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    val current = state ?: return

    val row: @Composable (Task) -> Unit = { task ->
        TaskRow(
            task = task,
            today = current.today,
            onToggle = { viewModel.toggleCompleted(task) },
            onOpen = { onOpenTask(task.id) },
            modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        )
    }
    val timed = current.agenda.filter { it.plannedMinute != null && it.plannedDate == current.today }
    val untimed = current.agenda - timed.toSet()
    val slots =
        (extraSlots + timed.map { task -> TimelineSlot("task-${task.id}", task.plannedMinute) { row(task) } })
            .sortedBy { it.sortKey }

    val main: LazyListScope.() -> Unit = {
        item(key = "now") { now() }
        scheduleItems(slots)
        untimedItems(current.toReschedule, untimed, row)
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
    TimelineLayout(title, main, side, modifier)
}

private fun LazyListScope.scheduleItems(slots: List<TimelineSlot>) {
    if (slots.isEmpty()) return
    item(key = "schedule-header") { SectionHeader(stringResource(Res.string.today_timeline)) }
    items(slots, key = { it.key }) { slot ->
        val minute = slot.minute
        val time =
            when {
                slot.allDay -> stringResource(Res.string.today_all_day)
                minute != null -> formatMinuteOfDay(minute)
                else -> ""
            }
        TimelineRow(time) {
            slot.content()
        }
    }
}

private fun LazyListScope.untimedItems(late: List<Task>, untimed: List<Task>, row: @Composable (Task) -> Unit) {
    if (late.isNotEmpty()) {
        item(key = "reschedule-header") { SectionHeader(stringResource(Res.string.today_reschedule)) }
        items(late, key = { "reschedule-${it.id}" }) { row(it) }
    }
    if (untimed.isEmpty()) {
        if (late.isEmpty()) item(key = "empty") { EmptyState(stringResource(Res.string.today_empty)) }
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

@Composable
private fun TimelineLayout(
    title: String,
    main: LazyListScope.() -> Unit,
    side: LazyListScope.() -> Unit,
    modifier: Modifier,
) {
    val spacing = AppTheme.spacing
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (LayoutWidths.isWide(maxWidth)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                LazyColumn(
                    modifier = Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax).fillMaxHeight(),
                    contentPadding = PaddingValues(start = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                    verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                ) {
                    item(key = "header") { PageHeader(title = title) }
                    main()
                }
                LazyColumn(
                    modifier = Modifier.widthIn(max = LayoutWidths.sideMax).weight(0.8f).fillMaxHeight(),
                    contentPadding =
                        PaddingValues(
                            end = spacing.pageHorizontal,
                            top = HEADER_OFFSET,
                            bottom = BOTTOM_SPACE,
                        ),
                    verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                    content = side,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
            ) {
                item(key = "header") { PageHeader(title = title) }
                side()
                main()
            }
        }
    }
}

private val HEADER_OFFSET = 72.dp
private val BOTTOM_SPACE = 96.dp
