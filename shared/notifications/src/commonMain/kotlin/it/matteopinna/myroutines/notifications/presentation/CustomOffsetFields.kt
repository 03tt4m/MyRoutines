package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.reminder_amount
import it.matteopinna.myroutines.notifications.resources.reminder_days_before
import it.matteopinna.myroutines.notifications.resources.reminder_unit_days
import it.matteopinna.myroutines.notifications.resources.reminder_unit_hours
import it.matteopinna.myroutines.notifications.resources.reminder_unit_minutes
import org.jetbrains.compose.resources.stringResource

private val UNITS = listOf(1, 60, MINUTES_PER_DAY)

/** A free amount of time before: a number and, for timed items, its unit. */
@Composable
internal fun CustomOffsetFields(
    isTimed: Boolean,
    amount: String,
    onAmount: (String) -> Unit,
    unit: Int,
    onUnit: (Int) -> Unit,
    invalid: Boolean,
) {
    OutlinedTextField(
        value = amount,
        onValueChange = { text -> onAmount(text.filter(Char::isDigit).take(4)) },
        label = {
            Text(
                stringResource(
                    if (isTimed) Res.string.reminder_amount else Res.string.reminder_days_before,
                ),
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = invalid,
        modifier = Modifier.fillMaxWidth(),
    )
    if (isTimed) UnitSelector(unit, onUnit)
}

@Composable
private fun UnitSelector(selected: Int, onSelect: (Int) -> Unit) {
    val labels =
        listOf(
            stringResource(Res.string.reminder_unit_minutes),
            stringResource(Res.string.reminder_unit_hours),
            stringResource(Res.string.reminder_unit_days),
        )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        UNITS.forEachIndexed { index, value ->
            SegmentedButton(
                selected = selected == value,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, UNITS.size),
                label = { Text(labels[index]) },
            )
        }
    }
}
