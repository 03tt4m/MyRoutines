package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.quick_day
import it.matteopinna.myroutines.feature.calendar.resources.quick_duration
import it.matteopinna.myroutines.feature.calendar.resources.quick_hours
import it.matteopinna.myroutines.feature.calendar.resources.quick_minutes
import it.matteopinna.myroutines.feature.calendar.resources.quick_no_day
import it.matteopinna.myroutines.feature.calendar.resources.quick_no_time
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val HOUR = 60
private const val USUAL_HOUR = 9
private val LABEL_WIDTH = 72.dp
private const val MAX_HOURS = 999
private val PART_WIDTH = 88.dp

@Composable
internal fun DayLine(day: LocalDate?, today: LocalDate, onDay: (LocalDate) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    Line(stringResource(Res.string.quick_day)) {
        OutlinedButton(onClick = { picking = true }) {
            Text(day?.longLabel(today) ?: stringResource(Res.string.quick_no_day))
        }
    }
    if (picking) {
        DatePickDialog(day ?: today, onDismiss = { picking = false }) {
            picking = false
            onDay(it)
        }
    }
}

/** A time of the day, chosen from the clock. */
@Composable
internal fun TimeLine(label: String, minute: Int?, onMinute: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val time = minute?.let { LocalTime(it / HOUR, it % HOUR) }
    Line(label) {
        OutlinedButton(onClick = { picking = true }) {
            Text(time?.let { timeText(it) } ?: stringResource(Res.string.quick_no_time))
        }
    }
    if (picking) {
        TimePickDialog(label, time ?: LocalTime(USUAL_HOUR, 0), onDismiss = { picking = false }) {
            picking = false
            onMinute(it.hour * HOUR + it.minute)
        }
    }
}

/** How long a task takes: shown like the start, written as hours and minutes. */
@Composable
internal fun DurationLine(minutes: Int, onMinutes: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.quick_duration)
    Line(label) {
        OutlinedButton(onClick = { picking = true }) { Text(durationText(minutes)) }
    }
    if (picking) {
        DurationDialog(label, minutes, onDismiss = { picking = false }) {
            picking = false
            onMinutes(it)
        }
    }
}

/** The length of an event, worked out from its start and end. */
@Composable
internal fun DurationBox(minutes: Int) {
    Line(stringResource(Res.string.quick_duration)) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.small) {
            Text(
                durationText(minutes),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.item, vertical = AppTheme.spacing.tight),
            )
        }
    }
}

@Composable
private fun DurationDialog(title: String, initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var minutes by remember { mutableStateOf(initial) }
    val hours = minutes / HOUR
    val rest = minutes % HOUR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
            ) {
                DurationPart(hours, MAX_HOURS, stringResource(Res.string.quick_hours)) { minutes = it * HOUR + rest }
                Text(":")
                DurationPart(rest, HOUR - 1, stringResource(Res.string.quick_minutes)) { minutes = hours * HOUR + it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(minutes) }, enabled = minutes > 0) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun DurationPart(value: Int, max: Int, unit: String, onValue: (Int) -> Unit) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { typed ->
            val digits = typed.filter(Char::isDigit).take(max.toString().length)
            onValue((digits.toIntOrNull() ?: 0).coerceAtMost(max))
        },
        placeholder = { Text("0") },
        suffix = { Text(unit) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.width(PART_WIDTH),
    )
}

@Composable
private fun Line(label: String, content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LABEL_WIDTH),
        )
        content()
    }
}
