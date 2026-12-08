package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskSize
import it.matteopinna.myroutines.feature.tasks.domain.withSize
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_clear_time
import it.matteopinna.myroutines.feature.tasks.resources.editor_duration_hours
import it.matteopinna.myroutines.feature.tasks.resources.editor_duration_minutes
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_time
import it.matteopinna.myroutines.feature.tasks.resources.editor_size_normal
import it.matteopinna.myroutines.feature.tasks.resources.editor_size_quick
import it.matteopinna.myroutines.feature.tasks.resources.editor_size_timed
import it.matteopinna.myroutines.feature.tasks.resources.editor_size_title
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60
private const val DURATION_DIGITS = 3
private val DEFAULT_TIME = LocalTime(9, 0)

/** Quick, normal or with a duration (ADR 0046). */
@Composable
internal fun SizeSelector(details: TaskDetails, onChange: (TaskDetails) -> Unit) {
    val sizes =
        listOf(
            TaskSize.QUICK to Res.string.editor_size_quick,
            TaskSize.NORMAL to Res.string.editor_size_normal,
            TaskSize.TIMED to Res.string.editor_size_timed,
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_size_title), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            sizes.forEachIndexed { index, (size, label) ->
                SegmentedButton(
                    selected = details.keptSize == size,
                    onClick = { if (details.keptSize != size) onChange(details.withSize(size)) },
                    shape = SegmentedButtonDefaults.itemShape(index, sizes.size),
                    label = { Text(stringResource(label)) },
                )
            }
        }
    }
}

/** A duration as hours and minutes; nothing or zero is no duration. */
@Composable
internal fun DurationField(
    label: String,
    minutes: Int?,
    onMinutes: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val hours = (minutes ?: 0) / MINUTES_PER_HOUR
    val rest = (minutes ?: 0) % MINUTES_PER_HOUR
    val send = { h: Int, m: Int -> onMinutes((h * MINUTES_PER_HOUR + m).takeIf { it > 0 }) }
    Column(modifier) {
        HintText(label)
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            DurationPart(
                label = stringResource(Res.string.editor_duration_hours),
                value = hours,
                onValue = { send(it, rest) },
                isError = isError,
                modifier = Modifier.weight(1f),
            )
            DurationPart(
                label = stringResource(Res.string.editor_duration_minutes),
                value = rest,
                onValue = { send(hours, it) },
                isError = isError,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DurationPart(
    label: String,
    value: Int,
    onValue: (Int) -> Unit,
    isError: Boolean,
    modifier: Modifier,
) {
    OutlinedTextField(
        value = value.takeIf { it > 0 }?.toString().orEmpty(),
        onValueChange = { text -> onValue(text.filter(Char::isDigit).take(DURATION_DIGITS).toIntOrNull() ?: 0) },
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

/** The time of day of a date, in minutes after midnight; shown only when the date is set. */
@Composable
internal fun TimeRow(label: String, minute: Int?, onMinute: (Int?) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val time = minute?.let { LocalTime(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }
    LabeledRow(label) {
        TextButton(onClick = { picking = true }) {
            Text(time?.toString() ?: stringResource(Res.string.editor_no_time))
        }
        if (time != null) {
            IconButton(onClick = { onMinute(null) }) {
                Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.editor_clear_time))
            }
        }
    }
    if (picking) {
        TimePickDialog(
            title = label,
            initial = time ?: DEFAULT_TIME,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onMinute(it.hour * MINUTES_PER_HOUR + it.minute)
            },
        )
    }
}
