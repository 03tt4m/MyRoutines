package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.repeat_escalate
import it.matteopinna.myroutines.notifications.resources.repeat_every
import it.matteopinna.myroutines.notifications.resources.repeat_every_hour
import it.matteopinna.myroutines.notifications.resources.repeat_never
import it.matteopinna.myroutines.notifications.resources.repeat_times
import it.matteopinna.myroutines.notifications.resources.repeat_title
import org.jetbrains.compose.resources.stringResource

private val INTERVALS = listOf(5, 15, 30, 60)
private val COUNTS = listOf(1, 3, 5)
private const val DEFAULT_COUNT = 3

/** Whether the reminder insists while unanswered, how often, how many times and whether it escalates. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RepeatFields(repeat: ReminderRepeat?, onChange: (ReminderRepeat?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.repeat_title), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = repeat == null,
                onClick = { onChange(null) },
                label = { Text(stringResource(Res.string.repeat_never)) },
            )
            INTERVALS.forEach { minutes ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = repeat?.everyMinutes == minutes,
                    onClick = {
                        onChange(repeat?.copy(everyMinutes = minutes) ?: ReminderRepeat(minutes, DEFAULT_COUNT))
                    },
                    label = {
                        Text(
                            if (minutes == INTERVALS.last()) {
                                stringResource(Res.string.repeat_every_hour)
                            } else {
                                stringResource(Res.string.repeat_every, minutes)
                            },
                        )
                    },
                )
            }
        }
        if (repeat != null) RepeatDetails(repeat, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatDetails(repeat: ReminderRepeat, onChange: (ReminderRepeat) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        COUNTS.forEach { count ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = repeat.times == count,
                onClick = { onChange(repeat.copy(times = count)) },
                label = { Text(stringResource(Res.string.repeat_times, count)) },
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.repeat_escalate),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Switch(checked = repeat.escalate, onCheckedChange = { onChange(repeat.copy(escalate = it)) })
    }
}
