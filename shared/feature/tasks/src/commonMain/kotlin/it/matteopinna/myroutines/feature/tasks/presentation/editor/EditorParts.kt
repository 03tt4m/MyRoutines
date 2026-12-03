package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_clear_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_suggestion
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_use
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_down
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_up
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_priority
import it.matteopinna.myroutines.feature.tasks.resources.editor_remove
import it.matteopinna.myroutines.feature.tasks.resources.editor_state
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtask_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtasks
import it.matteopinna.myroutines.feature.tasks.resources.editor_tier
import it.matteopinna.myroutines.feature.tasks.resources.editor_tier_hint
import it.matteopinna.myroutines.feature.tasks.resources.ok
import it.matteopinna.myroutines.feature.tasks.resources.priority_high
import it.matteopinna.myroutines.feature.tasks.resources.priority_low
import it.matteopinna.myroutines.feature.tasks.resources.priority_medium
import it.matteopinna.myroutines.feature.tasks.resources.priority_none
import it.matteopinna.myroutines.feature.tasks.resources.tier_essential
import it.matteopinna.myroutines.feature.tasks.resources.tier_optional
import it.matteopinna.myroutines.feature.tasks.resources.tier_target
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StateSelector(state: TaskState, onSelected: (TaskState) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    LabeledRow(stringResource(Res.string.editor_state)) {
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(stringResource(state.label()))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                TaskState.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.label())) },
                        onClick = {
                            expanded = false
                            onSelected(option)
                        },
                    )
                }
            }
        }
    }
}

/** Spec §7 tiers: what the Planner keeps when the day is too full. */
@Composable
internal fun TierSelector(tier: Tier, onSelected: (Tier) -> Unit) {
    val labels =
        mapOf(
            Tier.ESSENTIAL to stringResource(Res.string.tier_essential),
            Tier.TARGET to stringResource(Res.string.tier_target),
            Tier.OPTIONAL to stringResource(Res.string.tier_optional),
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_tier), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Tier.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == tier,
                    onClick = { onSelected(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, Tier.entries.size),
                    label = { Text(labels.getValue(option)) },
                )
            }
        }
        Text(
            stringResource(Res.string.editor_tier_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun PrioritySelector(priority: Priority, onSelected: (Priority) -> Unit) {
    val labels =
        mapOf(
            Priority.NONE to stringResource(Res.string.priority_none),
            Priority.LOW to stringResource(Res.string.priority_low),
            Priority.MEDIUM to stringResource(Res.string.priority_medium),
            Priority.HIGH to stringResource(Res.string.priority_high),
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_priority), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Priority.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == priority,
                    onClick = { onSelected(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, Priority.entries.size),
                    label = { Text(labels.getValue(option)) },
                )
            }
        }
    }
}

/** The duration learned from the Activity Ledger (spec §7): offered, never filled in by itself. */
@Composable
internal fun SuggestedEstimate(minutes: Int, onUse: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.editor_estimate_suggestion, minutes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onUse) { Text(stringResource(Res.string.editor_estimate_use)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateRow(label: String, date: LocalDate?, today: LocalDate, onDateChange: (LocalDate?) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    LabeledRow(label) {
        TextButton(onClick = { picking = true }) {
            Text(date?.let { shortDateLabel(it, today) } ?: stringResource(Res.string.editor_no_date))
        }
        if (date != null) {
            IconButton(onClick = { onDateChange(null) }) {
                Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.editor_clear_date))
            }
        }
    }
    if (picking) {
        DatePickDialog(
            initial = date ?: today,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onDateChange(it)
            },
        )
    }
}

@Composable
internal fun ChecklistSection(
    items: List<ChecklistItem>,
    onAdd: (String) -> Unit,
    onToggle: (ChecklistItem) -> Unit,
    onMove: (ChecklistItem, Int) -> Unit,
    onDelete: (ChecklistItem) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_checklist))
    EditorCard {
        items.forEachIndexed { index, item ->
            val colors = MaterialTheme.colorScheme
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.done, onCheckedChange = { onToggle(item) })
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onMove(item, -1) }, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.editor_move_up))
                }
                IconButton(onClick = { onMove(item, 1) }, enabled = index < items.lastIndex) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.editor_move_down),
                    )
                }
                IconButton(onClick = { onDelete(item) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.editor_remove))
                }
            }
        }
        CaptureField(
            placeholder = stringResource(Res.string.editor_checklist_add),
            actionLabel = stringResource(Res.string.editor_checklist_add),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun SubtasksSection(
    subtasks: List<Task>,
    today: LocalDate,
    onAdd: (String) -> Unit,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_subtasks))
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        subtasks.forEach { subtask ->
            TaskRow(task = subtask, today = today, onToggle = { onToggle(subtask) }, onOpen = { onOpen(subtask) })
        }
        CaptureField(
            placeholder = stringResource(Res.string.editor_subtask_add),
            actionLabel = stringResource(Res.string.editor_subtask_add),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LabeledRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        content()
    }
}
