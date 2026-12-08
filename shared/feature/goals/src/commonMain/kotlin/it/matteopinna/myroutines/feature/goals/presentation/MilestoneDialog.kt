package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.Milestone
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.add
import it.matteopinna.myroutines.feature.goals.resources.cancel
import it.matteopinna.myroutines.feature.goals.resources.editor_days
import it.matteopinna.myroutines.feature.goals.resources.editor_hours
import it.matteopinna.myroutines.feature.goals.resources.editor_none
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
import it.matteopinna.myroutines.feature.goals.resources.milestone_after
import it.matteopinna.myroutines.feature.goals.resources.milestone_due
import it.matteopinna.myroutines.feature.goals.resources.milestone_new
import it.matteopinna.myroutines.feature.goals.resources.milestone_threshold
import it.matteopinna.myroutines.feature.goals.resources.milestone_threshold_hint
import it.matteopinna.myroutines.feature.goals.resources.milestone_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** A new milestone. Its threshold, typed like the goal's levels, makes it reach itself (goals without period). */
@Composable
internal fun MilestoneDialog(
    goal: Goal,
    today: LocalDate,
    onDismiss: () -> Unit,
    others: List<Milestone>,
    onConfirm: (String, Double?, LocalDate?, String?) -> Unit,
) {
    var after by remember { mutableStateOf<String?>(null) }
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
                AfterPicker(others, after) { after = it }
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
                                it * DECIMAL_MINUTES_PER_HOUR
                            } else {
                                it
                            }
                        }
                    onConfirm(title, value?.takeIf { automatic && it > 0 }, due, after)
                },
            ) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** "Opens after": the milestone to reach first, if any. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AfterPicker(
    others: List<Milestone>,
    selected: String?,
    onSelected: (String?) -> Unit,
) {
    if (others.isEmpty()) return
    Hint(stringResource(Res.string.milestone_after))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        others.forEach { milestone ->
            FilterChip(
                selected = milestone.id == selected,
                onClick = { onSelected(milestone.id.takeIf { it != selected }) },
                label = { Text(milestone.title) },
            )
        }
    }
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
                    keyboardOptions = KeyboardOptions(keyboardType = amountKeyboard(goal.kind)),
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
            TextButton(
                onClick = { onConfirm(day, parseAmount(goal.kind, amount), note) },
            ) { Text(stringResource(Res.string.add)) }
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
