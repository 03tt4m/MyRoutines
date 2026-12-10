package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.WaitingTask
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_by
import it.matteopinna.myroutines.feature.calendar.resources.planner_early
import it.matteopinna.myroutines.feature.calendar.resources.planner_early_row
import it.matteopinna.myroutines.feature.calendar.resources.planner_empty
import it.matteopinna.myroutines.feature.calendar.resources.planner_excluded_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_include
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_here
import it.matteopinna.myroutines.feature.calendar.resources.planner_to_reschedule
import it.matteopinna.myroutines.feature.calendar.resources.planner_waiting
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
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        if (toReschedule.isNotEmpty()) {
            item(key = "late-header") { SectionHeader(stringResource(Res.string.planner_to_reschedule)) }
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
        items(state.ranked, key = { it.first.candidate.id }) { (scored, block) ->
            val id = scored.candidate.id
            RankedRow(
                scored = scored,
                block = block,
                late = state.late.any { it.id == id },
                // A goal block has no task behind it: nothing to open or to fix at a time.
                onOpen = { if (!scored.candidate.forGoal) actions.openTask(id) },
                onConfirm = { if (block != null) viewModel.schedule.placeAt(id, block.startMinute) },
                onChooseTime = { actions.chooseTime(id) },
                onExclude = { viewModel.toggleExcluded(id) },
            )
        }
        earlySection(state, viewModel, actions)
        waitingSection(waiting, actions)
        if (state.excluded.isNotEmpty()) {
            item(key = "excluded-header") { SectionHeader(stringResource(Res.string.planner_excluded_title)) }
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

private fun LazyListScope.earlySection(state: PlannerUiState, viewModel: PlannerViewModel, actions: PlannerActions) {
    if (state.early.isEmpty() || !state.canPlan) return
    item(key = "early-header") { SectionHeader(stringResource(Res.string.planner_early)) }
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
    item(key = "waiting-header") { SectionHeader(stringResource(Res.string.planner_waiting)) }
    items(waiting, key = { "waiting-${it.id}" }) { task ->
        val reason = stringResource(Res.string.planner_blocked_by, task.blockers.joinToString(", "))
        SideRow("${task.title} · $reason", { actions.openTask(task.id) }) {}
    }
}

@Composable
private fun SideRow(text: String, onOpen: () -> Unit, action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
            Text(text, Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        action()
    }
}
