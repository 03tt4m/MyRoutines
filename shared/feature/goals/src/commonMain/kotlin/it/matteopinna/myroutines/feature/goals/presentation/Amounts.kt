package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.add
import it.matteopinna.myroutines.feature.goals.resources.cancel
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
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** An entry added by hand: time is "h:mm" or plain minutes. */
internal fun parseAmount(kind: GoalKind, text: String): Double? =
    if (kind == GoalKind.TIME && ':' in text) parseClock(text) else parseNumber(text)

internal fun amountKeyboard(kind: GoalKind): KeyboardType =
    if (kind == GoalKind.TIME) KeyboardType.Text else KeyboardType.Decimal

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
            GoalKind.TIME, GoalKind.RULES -> Res.string.entry_amount_minutes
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
                    keyboardOptions = KeyboardOptions(keyboardType = amountKeyboard(goal.kind.entryKind())),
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
                onClick = { onConfirm(day, parseAmount(goal.kind.entryKind(), amount), note) },
            ) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Conditions take their entries as minutes, like time goals. */
private fun GoalKind.entryKind() = if (this == GoalKind.RULES) GoalKind.TIME else this
