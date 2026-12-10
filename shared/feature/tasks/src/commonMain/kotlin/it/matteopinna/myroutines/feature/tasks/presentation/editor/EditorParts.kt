package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_clear_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_suggestion
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_use
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_priority
import it.matteopinna.myroutines.feature.tasks.resources.editor_state
import it.matteopinna.myroutines.feature.tasks.resources.editor_tier
import it.matteopinna.myroutines.feature.tasks.resources.editor_tier_hint
import it.matteopinna.myroutines.feature.tasks.resources.priority_high
import it.matteopinna.myroutines.feature.tasks.resources.priority_low
import it.matteopinna.myroutines.feature.tasks.resources.priority_medium
import it.matteopinna.myroutines.feature.tasks.resources.priority_none
import it.matteopinna.myroutines.feature.tasks.resources.tier_essential
import it.matteopinna.myroutines.feature.tasks.resources.tier_optional
import it.matteopinna.myroutines.feature.tasks.resources.tier_target
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val DERIVED_STATES = setOf(TaskState.PLANNED, TaskState.IN_PROGRESS, TaskState.BLOCKED)

@Composable
internal fun StateSelector(state: TaskState, onSelected: (TaskState) -> Unit) {
    // Planned, in progress and blocked follow from what the task really is; only the choices are offered.
    var expanded by remember { mutableStateOf(false) }
    LabeledRow(stringResource(Res.string.editor_state)) {
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(stringResource(state.label()))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                TaskState.entries.filter { it !in DERIVED_STATES }.forEach { option ->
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
        SegmentedPills(
            options = Tier.entries.map { option -> labels.getValue(option) },
            selected = Tier.entries.indexOfFirst { option -> option == tier },
            onSelected = { chosen ->
                val option = Tier.entries[chosen]
                onSelected(option)
            },
            modifier = Modifier.fillMaxWidth(),
            stretch = true,
        )
        Text(
            stringResource(Res.string.editor_tier_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun PrioritySelector(priority: Priority, onSelected: (Priority) -> Unit) {
    val labels =
        mapOf(
            Priority.NONE to stringResource(Res.string.priority_none),
            Priority.LOW to stringResource(Res.string.priority_low),
            Priority.MEDIUM to stringResource(Res.string.priority_medium),
            Priority.HIGH to stringResource(Res.string.priority_high),
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_priority), style = MaterialTheme.typography.bodyLarge)
        SegmentedPills(
            options = Priority.entries.map { option -> labels.getValue(option) },
            selected = Priority.entries.indexOfFirst { option -> option == priority },
            onSelected = { chosen ->
                val option = Priority.entries[chosen]
                onSelected(option)
            },
            modifier = Modifier.fillMaxWidth(),
            stretch = true,
        )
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
fun DateRow(label: String, date: LocalDate?, today: LocalDate, onDateChange: (LocalDate?) -> Unit) {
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
