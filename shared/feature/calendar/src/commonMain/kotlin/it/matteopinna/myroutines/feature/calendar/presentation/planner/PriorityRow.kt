package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.WaitingTask
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_order
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_by
import it.matteopinna.myroutines.feature.calendar.resources.planner_early
import it.matteopinna.myroutines.feature.calendar.resources.planner_early_row
import it.matteopinna.myroutines.feature.calendar.resources.planner_empty
import it.matteopinna.myroutines.feature.calendar.resources.planner_excluded_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_include
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_here
import it.matteopinna.myroutines.feature.calendar.resources.planner_priorities_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_priorities_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_to_reschedule
import it.matteopinna.myroutines.feature.calendar.resources.planner_waiting
import it.matteopinna.myroutines.feature.calendar.resources.week_tab_unplanned
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PriorityList(
    state: PlannerUiState,
    toReschedule: List<ScheduledTask>,
    waiting: List<WaitingTask>,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    modifier: Modifier,
) {
    val drag = remember { PriorityDrag() }
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        if (toReschedule.isNotEmpty()) {
            item(key = "late-header") { SectionHeader(stringResource(Res.string.planner_to_reschedule), headerSpace()) }
            items(toReschedule, key = { "late-${it.id}" }) { task ->
                SideRow("${task.title} · ${task.day}", { actions.openTask(task.id) }) {
                    TextButton(onClick = { actions.chooseTime(task.id) }) {
                        Text(stringResource(Res.string.planner_move_here))
                    }
                }
            }
        }
        if (state.ranked.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.planner_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        rankedSection(state, drag, viewModel, actions)
        earlySection(state, viewModel, actions)
        waitingSection(waiting, actions)
        if (state.excluded.isNotEmpty()) {
            item(
                key = "excluded-header",
            ) { SectionHeader(stringResource(Res.string.planner_excluded_title), headerSpace()) }
            items(state.excluded, key = { "excluded-${it.id}" }) { candidate ->
                SideRow(candidate.title, { actions.openTask(candidate.id) }) {
                    TextButton(onClick = { viewModel.toggleExcluded(candidate.id) }) {
                        Text(stringResource(Res.string.planner_include))
                    }
                }
            }
        }
    }
}

/** The tasks of the plan first, with the time they take; then those still to place. */
private fun LazyListScope.rankedSection(
    state: PlannerUiState,
    drag: PriorityDrag,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
) {
    val (inPlan, left) = state.ranked.partition { it.second != null }
    val shown = RankedList(inPlan + left, drag, state, viewModel, actions)
    if (inPlan.isNotEmpty()) {
        item(key = "plan-header") {
            val today = state.day == state.today
            val title = if (today) Res.string.planner_priorities_today else Res.string.planner_priorities_day
            val minutes = inPlan.sumOf { (_, block) -> block?.let { it.endMinute - it.startMinute } ?: 0 }
            GroupHeader("${stringResource(title)} · ${durationText(minutes)}", state.reordered, viewModel)
        }
        rankedItems(inPlan, shown)
    }
    if (left.isNotEmpty()) {
        item(key = "left-header") {
            val automatic = state.reordered && inPlan.isEmpty()
            GroupHeader(stringResource(Res.string.week_tab_unplanned), automatic, viewModel)
        }
        rankedItems(left, shown)
    }
}

/** The name of a group; once the priorities were moved by hand, the way back to the order by score. */
@Composable
private fun GroupHeader(text: String, automatic: Boolean, viewModel: PlannerViewModel) {
    Row(headerSpace(), verticalAlignment = Alignment.CenterVertically) {
        SectionHeader(text, Modifier.weight(1f))
        if (automatic) {
            TextButton(onClick = { viewModel.schedule.arrange(emptyList()) }) {
                Text(stringResource(Res.string.planner_auto_order))
            }
        }
    }
}

/** The space a header keeps from what is above and below it: the list itself leaves none. */
@Composable
private fun headerSpace(): Modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.item)

private fun LazyListScope.earlySection(state: PlannerUiState, viewModel: PlannerViewModel, actions: PlannerActions) {
    if (state.early.isEmpty() || !state.canPlan) return
    item(key = "early-header") { SectionHeader(stringResource(Res.string.planner_early), headerSpace()) }
    items(state.early, key = { "early-${it.id}" }) { task ->
        SideRow(
            stringResource(Res.string.planner_early_row, task.title, task.plannedDate.toString()),
            { actions.openTask(task.id) },
        ) {
            TextButton(onClick = { viewModel.schedule.moveHere(task.id) }) {
                Text(stringResource(Res.string.planner_move_here))
            }
        }
    }
}

private fun LazyListScope.waitingSection(waiting: List<WaitingTask>, actions: PlannerActions) {
    if (waiting.isEmpty()) return
    item(key = "waiting-header") { SectionHeader(stringResource(Res.string.planner_waiting), headerSpace()) }
    items(waiting, key = { "waiting-${it.id}" }) { task ->
        val reason = stringResource(Res.string.planner_blocked_by, task.blockers.joinToString(", "))
        SideRow("${task.title} · $reason", { actions.openTask(task.id) }) {}
    }
}

@Composable
private fun SideRow(text: String, onOpen: () -> Unit, action: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = AppTheme.spacing.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
            Text(text, Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        action()
    }
}
