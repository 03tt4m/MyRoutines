package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.cancel
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.quiet_days
import it.matteopinna.myroutines.notifications.resources.quiet_dialog_title
import it.matteopinna.myroutines.notifications.resources.quiet_every_day
import it.matteopinna.myroutines.notifications.resources.quiet_from
import it.matteopinna.myroutines.notifications.resources.quiet_next_day
import it.matteopinna.myroutines.notifications.resources.quiet_to
import it.matteopinna.myroutines.notifications.resources.save
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val DAY_LETTERS = listOf("L", "M", "M", "G", "V", "S", "D")

private val DAY_SHORT = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

@Composable
internal fun rangeLabel(period: QuietPeriod): String {
    val base = "${ReminderLabels.clock(period.startMinute)} - ${ReminderLabels.clock(period.endMinute)}"
    return if (period.crossesMidnight) "$base, ${stringResource(Res.string.quiet_next_day)}" else base
}

@Composable
internal fun daysLabel(days: Set<DayOfWeek>): String =
    if (days.size == DayOfWeek.entries.size) {
        stringResource(Res.string.quiet_every_day).replaceFirstChar { it.uppercase() }
    } else {
        DayOfWeek.entries
            .filter { it in days }
            .joinToString(
                ", ",
            ) { DAY_SHORT[it.ordinal] }
            .replaceFirstChar { it.uppercase() }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuietPeriodDialog(
    initial: QuietPeriod,
    onDismiss: () -> Unit,
    onSave: (QuietPeriod) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var period by remember(initial) { mutableStateOf(initial) }
    var picking by remember { mutableStateOf<Boolean?>(null) } // true = start, false = end
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.quiet_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.quiet_from))
                    TextButton(onClick = { picking = true }) { Text(ReminderLabels.clock(period.startMinute)) }
                    Text(stringResource(Res.string.quiet_to))
                    TextButton(onClick = { picking = false }) { Text(ReminderLabels.clock(period.endMinute)) }
                }
                if (period.crossesMidnight) {
                    Text(
                        stringResource(Res.string.quiet_next_day).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(stringResource(Res.string.quiet_days), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = day in period.days,
                            onClick = {
                                period =
                                    period.copy(days = if (day in period.days) period.days - day else period.days + day)
                            },
                            label = { Text(DAY_LETTERS[day.ordinal]) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(period) }) { Text(stringResource(Res.string.save)) } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text(stringResource(Res.string.delete)) }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
    picking?.let { start ->
        TimePickDialog(
            title = stringResource(if (start) Res.string.quiet_from else Res.string.quiet_to),
            initial = timeOfDay(if (start) period.startMinute else period.endMinute),
            onDismiss = { picking = null },
            onConfirm = { time ->
                period =
                    if (start) {
                        period.copy(
                            startMinute = time.minuteOfDay(),
                        )
                    } else {
                        period.copy(endMinute = time.minuteOfDay())
                    }
                picking = null
            },
        )
    }
}

/** Asks before something that does not go to the Trash is deleted (E-A13-1). */
@Composable
internal fun ConfirmDelete(title: StringResource, text: StringResource, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun SettingRow(title: String, hint: String, trailing: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}
