package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.data.OverdueNotificationMode
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.minuteOfDay
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.cancel
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.quiet_add
import it.matteopinna.myroutines.notifications.resources.quiet_days
import it.matteopinna.myroutines.notifications.resources.quiet_dialog_title
import it.matteopinna.myroutines.notifications.resources.quiet_every_day
import it.matteopinna.myroutines.notifications.resources.quiet_from
import it.matteopinna.myroutines.notifications.resources.quiet_next_day
import it.matteopinna.myroutines.notifications.resources.quiet_to
import it.matteopinna.myroutines.notifications.resources.save
import it.matteopinna.myroutines.notifications.resources.settings_default_time
import it.matteopinna.myroutines.notifications.resources.settings_default_time_hint
import it.matteopinna.myroutines.notifications.resources.settings_enabled
import it.matteopinna.myroutines.notifications.resources.settings_enabled_hint
import it.matteopinna.myroutines.notifications.resources.settings_event_default
import it.matteopinna.myroutines.notifications.resources.settings_none
import it.matteopinna.myroutines.notifications.resources.settings_overdue
import it.matteopinna.myroutines.notifications.resources.settings_overdue_format
import it.matteopinna.myroutines.notifications.resources.settings_overdue_hint
import it.matteopinna.myroutines.notifications.resources.settings_overdue_individual
import it.matteopinna.myroutines.notifications.resources.settings_overdue_summary
import it.matteopinna.myroutines.notifications.resources.settings_quiet
import it.matteopinna.myroutines.notifications.resources.settings_quiet_hint
import it.matteopinna.myroutines.notifications.resources.settings_reminders
import it.matteopinna.myroutines.notifications.resources.settings_snooze
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val DAY_LETTERS = listOf("L", "M", "M", "G", "V", "S", "D")
private val DAY_SHORT = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

/** Settings, "Promemoria e notifiche": what rings on this device, and the quiet hours. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<NotificationSettingsViewModel>()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val periods by viewModel.periods.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var pickingDefault by rememberSaveable { mutableStateOf(false) }
    var pickingOverdue by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<QuietPeriod?>(null) }
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.settings_reminders),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card {
            SettingRow(stringResource(Res.string.settings_enabled), stringResource(Res.string.settings_enabled_hint)) {
                Switch(checked = preferences.enabled, onCheckedChange = { viewModel.setEnabled(it) })
            }
            SettingRow(
                stringResource(Res.string.settings_default_time),
                stringResource(Res.string.settings_default_time_hint),
            ) {
                TextButton(
                    onClick = { pickingDefault = true },
                ) { Text(ReminderLabels.clock(preferences.defaultMinute)) }
            }
            SettingRow(
                stringResource(Res.string.settings_overdue),
                stringResource(Res.string.settings_overdue_hint),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    preferences.overdueMinute?.let { minute ->
                        TextButton(onClick = { pickingOverdue = true }) { Text(ReminderLabels.clock(minute)) }
                    }
                    Switch(
                        checked = preferences.overdueMinute != null,
                        onCheckedChange = { on ->
                            viewModel.setOverdueMinute(if (on) preferences.defaultMinute else null)
                        },
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.settings_overdue_format), style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    OverdueNotificationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.overdueMode == mode,
                            onClick = { viewModel.setOverdueMode(mode) },
                            label = {
                                val label =
                                    if (mode == OverdueNotificationMode.SUMMARY) {
                                        Res.string.settings_overdue_summary
                                    } else {
                                        Res.string.settings_overdue_individual
                                    }
                                Text(stringResource(label))
                            },
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.settings_snooze), style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    ReminderPreferences.SNOOZE_CHOICES.forEach { minutes ->
                        FilterChip(
                            selected = preferences.snoozeMinutes == minutes,
                            onClick = { viewModel.setSnoozeMinutes(minutes) },
                            label = { Text(ReminderLabels.duration(minutes)) },
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.settings_event_default), style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    ReminderPreferences.EVENT_DEFAULT_CHOICES.forEach { minutes ->
                        FilterChip(
                            selected = preferences.eventDefaultMinutes == minutes,
                            onClick = { viewModel.setEventDefault(minutes) },
                            label = {
                                Text(
                                    when (minutes) {
                                        null -> stringResource(Res.string.settings_none)
                                        0 -> "All'inizio"
                                        else -> ReminderLabels.duration(minutes) + " prima"
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        Text(
            stringResource(Res.string.settings_quiet),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card {
            Text(
                stringResource(Res.string.settings_quiet_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            periods.forEach { period ->
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { editing = period },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rangeLabel(period), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            daysLabel(period.days),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = period.enabled, onCheckedChange = { viewModel.save(period.copy(enabled = it)) {} })
                }
            }
            TextButton(onClick = { editing = QuietPeriod(id = "", startMinute = 22 * 60, endMinute = 7 * 60) }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.quiet_add))
            }
        }
    }

    if (pickingDefault) {
        TimePickDialog(
            title = stringResource(Res.string.settings_default_time),
            initial = timeOfDay(preferences.defaultMinute),
            onDismiss = { pickingDefault = false },
            onConfirm = {
                viewModel.setDefaultMinute(it.minuteOfDay())
                pickingDefault = false
            },
        )
    }
    if (pickingOverdue) {
        TimePickDialog(
            title = stringResource(Res.string.settings_overdue),
            initial = timeOfDay(preferences.overdueMinute ?: preferences.defaultMinute),
            onDismiss = { pickingOverdue = false },
            onConfirm = {
                viewModel.setOverdueMinute(it.minuteOfDay())
                pickingOverdue = false
            },
        )
    }
    editing?.let { period ->
        QuietPeriodDialog(
            initial = period,
            onDismiss = { editing = null },
            onSave = { viewModel.save(it) { editing = null } },
            onDelete =
                if (period.id.isBlank()) {
                    null
                } else {
                    {
                        viewModel.delete(period)
                        editing = null
                    }
                },
        )
    }
}

@Composable
private fun rangeLabel(period: QuietPeriod): String {
    val base = "${ReminderLabels.clock(period.startMinute)} - ${ReminderLabels.clock(period.endMinute)}"
    return if (period.crossesMidnight) "$base, ${stringResource(Res.string.quiet_next_day)}" else base
}

@Composable
private fun daysLabel(days: Set<DayOfWeek>): String =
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
private fun QuietPeriodDialog(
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

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sectionGap),
    ) { content() }
}

@Composable
private fun SettingRow(title: String, hint: String, trailing: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}
