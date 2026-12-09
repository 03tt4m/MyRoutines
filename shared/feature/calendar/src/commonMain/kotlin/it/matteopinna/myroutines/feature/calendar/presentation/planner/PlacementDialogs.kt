package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.planner_block_slot
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_to
import it.matteopinna.myroutines.feature.calendar.resources.planner_choose_time
import it.matteopinna.myroutines.feature.calendar.resources.planner_empty
import it.matteopinna.myroutines.feature.calendar.resources.planner_place_at
import it.matteopinna.myroutines.feature.calendar.resources.planner_unschedule
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60

/** Choosing a time without dragging: a task for the hour tapped, or the hour for a task. */
@Composable
internal fun PlacementDialogs(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    slot: Int?,
    timing: String?,
    onClose: () -> Unit,
) {
    // The hour a "Blocca fascia" started from; the dialog then asks where the block ends.
    var blockFrom by remember { mutableStateOf<Int?>(null) }
    var pendingBand by remember { mutableStateOf<IntRange?>(null) }
    val choosing = blockFrom == null && pendingBand == null
    if (slot != null && current.canPlan && choosing) {
        val tasks = current.ranked.map { it.first.candidate }.filterNot { it.forGoal }
        AlertDialog(
            onDismissRequest = onClose,
            title = { Text(stringResource(Res.string.planner_place_at, timeText(slot.toTime()))) },
            text = {
                if (tasks.isEmpty()) {
                    Text(stringResource(Res.string.planner_empty))
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(tasks, key = { it.id }) { task ->
                            TextButton(
                                onClick = {
                                    viewModel.schedule.placeAt(task.id, slot)
                                    onClose()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(task.title, Modifier.fillMaxWidth()) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
            dismissButton = {
                TextButton(onClick = { blockFrom = slot }) { Text(stringResource(Res.string.planner_block_slot)) }
            },
        )
    }
    blockFrom?.let { from ->
        val limit = 24 * MINUTES_PER_HOUR - 1
        TimePickDialog(
            title = stringResource(Res.string.planner_blocked_to),
            initial = minOf(from + MINUTES_PER_HOUR, limit).toTime(),
            onDismiss = {
                blockFrom = null
                onClose()
            },
            onConfirm = {
                val end = it.hour * MINUTES_PER_HOUR + it.minute
                if (end > from) pendingBand = from..end
                blockFrom = null
            },
        )
    }
    pendingBand?.let { band ->
        val close = {
            pendingBand = null
            onClose()
        }
        BandNameDialog("", onDismiss = close) { name ->
            val ranges = BlockedHours.of(band.first, band.last)
            viewModel.saveBlockedHours(
                current.blocked + ranges,
                BlockedScope.THIS_DAY,
                current.blockedNames + ranges.take(1).map { it to name }.filter { name.isNotEmpty() },
            )
            close()
        }
    }
    if (timing != null) {
        TimePickDialog(
            title = stringResource(Res.string.planner_choose_time),
            initial = LocalTime(current.availability.start.hour, current.availability.start.minute),
            onDismiss = onClose,
            onConfirm = {
                viewModel.schedule.placeAt(timing, it.hour * MINUTES_PER_HOUR + it.minute)
                onClose()
            },
        )
    }
}

@Composable
internal fun TaskTimeButtons(taskId: String, viewModel: PlannerViewModel, actions: PlannerActions) {
    Row {
        TextButton(onClick = { actions.chooseTime(taskId) }) {
            Text(stringResource(Res.string.planner_choose_time))
        }
        TextButton(onClick = { viewModel.schedule.unschedule(taskId) }) {
            Text(stringResource(Res.string.planner_unschedule))
        }
    }
}

/** On a phone the task covers the Planner, which stays as it was underneath. */
@Composable
internal fun TaskOverlay(
    taskId: String,
    taskPage: TaskPageSlot,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding().padding(top = 4.dp)) {
                TaskTimeButtons(taskId, viewModel, actions)
                taskPage(taskId, onClose, Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}
