package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.add
import it.matteopinna.myroutines.feature.goals.resources.cancel
import it.matteopinna.myroutines.feature.goals.resources.confirm
import it.matteopinna.myroutines.feature.goals.resources.delete
import it.matteopinna.myroutines.feature.goals.resources.delete_text
import it.matteopinna.myroutines.feature.goals.resources.delete_title
import it.matteopinna.myroutines.feature.goals.resources.editor_days
import it.matteopinna.myroutines.feature.goals.resources.editor_hours
import it.matteopinna.myroutines.feature.goals.resources.editor_none
import it.matteopinna.myroutines.feature.goals.resources.editor_reason
import it.matteopinna.myroutines.feature.goals.resources.entry_add
import it.matteopinna.myroutines.feature.goals.resources.entry_add_measure
import it.matteopinna.myroutines.feature.goals.resources.entry_amount
import it.matteopinna.myroutines.feature.goals.resources.entry_amount_days
import it.matteopinna.myroutines.feature.goals.resources.entry_amount_measure
import it.matteopinna.myroutines.feature.goals.resources.entry_amount_minutes
import it.matteopinna.myroutines.feature.goals.resources.entry_amount_percent
import it.matteopinna.myroutines.feature.goals.resources.entry_day
import it.matteopinna.myroutines.feature.goals.resources.entry_measure_hint
import it.matteopinna.myroutines.feature.goals.resources.entry_negative_hint
import it.matteopinna.myroutines.feature.goals.resources.entry_note
import it.matteopinna.myroutines.feature.goals.resources.link_choose
import it.matteopinna.myroutines.feature.goals.resources.link_options_empty
import it.matteopinna.myroutines.feature.goals.resources.milestone_due
import it.matteopinna.myroutines.feature.goals.resources.milestone_new
import it.matteopinna.myroutines.feature.goals.resources.milestone_threshold
import it.matteopinna.myroutines.feature.goals.resources.milestone_threshold_hint
import it.matteopinna.myroutines.feature.goals.resources.milestone_title
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower_text
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower_title
import it.matteopinna.myroutines.feature.goals.resources.proposal_move_text
import it.matteopinna.myroutines.feature.goals.resources.proposal_move_title
import it.matteopinna.myroutines.feature.goals.resources.state_reason_hint
import it.matteopinna.myroutines.feature.goals.resources.state_reason_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60.0

@Composable
private fun ReasonField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Abandoning or archiving: the reason is optional (spec C7). */
@Composable
internal fun ReasonDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.state_reason_title))
                ReasonField(reason, stringResource(Res.string.state_reason_hint)) { reason = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(reason) }) { Text(stringResource(Res.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Confirms a proposal: a lower target ([lower]) or a new deadline ([move]). Nothing changes without it. */
@Composable
internal fun ProposalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    lower: String? = null,
    move: String? = null,
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (lower !=
                        null
                    ) {
                        Res.string.proposal_lower_title
                    } else {
                        Res.string.proposal_move_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(
                    if (lower != null) {
                        stringResource(Res.string.proposal_lower_text, lower)
                    } else {
                        stringResource(Res.string.proposal_move_text, move.orEmpty())
                    },
                )
                ReasonField(reason, stringResource(Res.string.editor_reason)) { reason = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(reason) }) { Text(stringResource(Res.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun DeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.delete_title)) },
        text = { Text(stringResource(Res.string.delete_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Picks what to link: first the type, then the item. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinkDialog(options: List<LinkOption>, onDismiss: () -> Unit, onPick: (LinkOption) -> Unit) {
    var type by remember { mutableStateOf(LinkType.PROJECT) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.link_choose)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    LinkType.entries.forEach { entry ->
                        FilterChip(
                            selected = type == entry,
                            onClick = { type = entry },
                            label = { Text(stringResource(entry.label())) },
                        )
                    }
                }
                val shown = options.filter { it.type == type }
                if (shown.isEmpty()) {
                    Hint(stringResource(Res.string.link_options_empty))
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(shown, key = { it.type.name + it.id }) { option ->
                            Text(
                                option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onPick(option) }
                                        .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** A new milestone. Its threshold, typed like the goal's levels, makes it reach itself (goals without period). */
@Composable
internal fun MilestoneDialog(
    goal: Goal,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (String, Double?, LocalDate?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var threshold by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<LocalDate?>(null) }
    val automatic = goal.period == GoalPeriod.NONE
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.milestone_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.milestone_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (automatic) {
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text(stringResource(Res.string.milestone_threshold)) },
                        suffix = { Text(levelSuffix(goal)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Hint(stringResource(Res.string.milestone_threshold_hint))
                }
                DateField(
                    stringResource(
                        Res.string.milestone_due,
                    ),
                    due,
                    today,
                    stringResource(Res.string.editor_none),
                    onChange = {
                        due =
                            it
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val value =
                        parseNumber(threshold)?.let {
                            if (goal.kind ==
                                GoalKind.TIME
                            ) {
                                it * MINUTES_PER_HOUR
                            } else {
                                it
                            }
                        }
                    onConfirm(title, value?.takeIf { automatic && it > 0 }, due)
                },
            ) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Progress by hand or a correction: time in minutes, the rest in the goal's measure. */
@Composable
internal fun EntryDialog(
    goal: Goal,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, Double?, String) -> Unit,
) {
    var amount by remember { mutableStateOf(if (goal.kind == GoalKind.CONSISTENCY) "1" else "") }
    val measure = goal.kind == GoalKind.OUTCOME
    var note by remember { mutableStateOf("") }
    var day by remember { mutableStateOf(today) }
    val label =
        when (goal.kind) {
            GoalKind.TIME -> Res.string.entry_amount_minutes
            GoalKind.FREQUENCY, GoalKind.CONSISTENCY -> Res.string.entry_amount_days
            GoalKind.QUANTITY, GoalKind.COMPOUND -> Res.string.entry_amount
            GoalKind.COMPLETION -> Res.string.entry_amount_percent
            GoalKind.OUTCOME -> Res.string.entry_amount_measure
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (measure) Res.string.entry_add_measure else Res.string.entry_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(label)) },
                    suffix =
                        goal.unit.takeIf { (goal.kind == GoalKind.QUANTITY || measure) && it.isNotBlank() }?.let {
                            {
                                Text(
                                    it,
                                )
                            }
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Hint(stringResource(if (measure) Res.string.entry_measure_hint else Res.string.entry_negative_hint))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(Res.string.entry_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(stringResource(Res.string.entry_day), day, today, "", clearable = false, onChange = {
                    if (it !=
                        null
                    ) {
                        day = it
                    }
                })
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(day, parseNumber(amount), note) }) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun levelSuffix(goal: Goal): String =
    when (goal.kind) {
        GoalKind.TIME -> stringResource(Res.string.editor_hours)
        GoalKind.COMPLETION -> "%"
        GoalKind.CONSISTENCY -> stringResource(Res.string.editor_days)
        GoalKind.FREQUENCY, GoalKind.QUANTITY, GoalKind.OUTCOME, GoalKind.COMPOUND -> goal.unit
    }
