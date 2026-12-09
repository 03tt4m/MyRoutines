package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.field_outcome
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun TimeField(
    label: StringResource,
    value: Instant,
    timeZone: TimeZone,
    modifier: Modifier = Modifier,
    onChange: (LocalTime) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { picking = true }, modifier = modifier) {
        Text("${stringResource(label)} ${timeText(value, timeZone)}")
    }
    if (picking) {
        TimePickDialog(
            title = stringResource(label),
            initial = value.toLocalDateTime(timeZone).time,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}

@Composable
internal fun OutcomeSelector(outcome: ActivityOutcome, onSelected: (ActivityOutcome) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "${stringResource(Res.string.field_outcome)}: ${stringResource(outcome.label())}",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ActivityOutcome.entries.forEach { option ->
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
