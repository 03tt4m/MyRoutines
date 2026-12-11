package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_open_task
import it.matteopinna.myroutines.feature.calendar.resources.event_presence_absent
import it.matteopinna.myroutines.feature.calendar.resources.event_presence_label
import it.matteopinna.myroutines.feature.calendar.resources.event_presence_present
import it.matteopinna.myroutines.feature.calendar.resources.event_presence_unsure
import it.matteopinna.myroutines.feature.calendar.resources.event_task
import it.matteopinna.myroutines.feature.calendar.resources.event_task_none
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PresenceSelector(presence: Presence, onSelected: (Presence) -> Unit) {
    Text(text = stringResource(Res.string.event_presence_label), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Presence.entries.forEach { option ->
            val label =
                when (option) {
                    Presence.PRESENT -> stringResource(Res.string.event_presence_present)
                    Presence.ABSENT -> stringResource(Res.string.event_presence_absent)
                    Presence.UNSURE -> stringResource(Res.string.event_presence_unsure)
                }
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = option == presence,
                onClick = { onSelected(option) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
internal fun TaskPicker(
    tasks: List<TaskTarget>,
    selectedId: String?,
    onSelected: (TaskTarget?) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val selected = tasks.firstOrNull { it.id == selectedId }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.event_task),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Column {
            TextButton(onClick = { open = true }) {
                Text(selected?.title ?: stringResource(Res.string.event_task_none), maxLines = 1)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                tasks.forEach { task ->
                    DropdownMenuItem(
                        text = { Text(task.title, maxLines = 1) },
                        onClick = {
                            open = false
                            onSelected(task)
                        },
                    )
                }
            }
        }
    }
    if (selectedId != null) {
        TextButton(onClick = { onOpenTask(selectedId) }) { Text(stringResource(Res.string.event_open_task)) }
    }
}

@Composable
internal fun DateTimeRow(
    label: String,
    date: LocalDate,
    time: LocalTime?,
    today: LocalDate,
    /** False for a whole Google series: its days stay with Google, only the time changes. */
    dateEditable: Boolean = true,
    onChange: (LocalDate, LocalTime?) -> Unit,
) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = { pickingDate = true }, enabled = dateEditable) { Text(shortDateLabel(date, today)) }
        if (time != null) {
            TextButton(onClick = { pickingTime = true }) { Text(timeText(time)) }
        }
    }
    if (pickingDate) {
        DatePickDialog(date, onDismiss = { pickingDate = false }) {
            pickingDate = false
            onChange(it, time)
        }
    }
    if (pickingTime && time != null) {
        TimePickDialog(label, time, onDismiss = { pickingTime = false }) {
            pickingTime = false
            onChange(date, it)
        }
    }
}
