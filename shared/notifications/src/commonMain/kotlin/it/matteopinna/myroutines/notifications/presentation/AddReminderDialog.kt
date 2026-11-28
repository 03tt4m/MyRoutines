package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.MINUTES_PER_DAY
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.minuteOfDay
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.add
import it.matteopinna.myroutines.notifications.resources.cancel
import it.matteopinna.myroutines.notifications.resources.reminder_amount
import it.matteopinna.myroutines.notifications.resources.reminder_at
import it.matteopinna.myroutines.notifications.resources.reminder_custom
import it.matteopinna.myroutines.notifications.resources.reminder_days_before
import it.matteopinna.myroutines.notifications.resources.reminder_dialog_title
import it.matteopinna.myroutines.notifications.resources.reminder_important
import it.matteopinna.myroutines.notifications.resources.reminder_important_hint
import it.matteopinna.myroutines.notifications.resources.reminder_time
import it.matteopinna.myroutines.notifications.resources.reminder_unit_days
import it.matteopinna.myroutines.notifications.resources.reminder_unit_hours
import it.matteopinna.myroutines.notifications.resources.reminder_unit_minutes
import org.jetbrains.compose.resources.stringResource

private val TIMED_PRESETS = listOf(0, 5, 10, 15, 30, 60, 120, MINUTES_PER_DAY)
private val DAY_PRESETS = listOf(0, 1, 2, 7)
private val UNITS = listOf(1, 60, MINUTES_PER_DAY)
private const val CUSTOM = -1

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddReminderDialog(
    anchors: List<ReminderAnchor>,
    timed: (ReminderAnchor) -> Boolean,
    defaultMinute: Int,
    onDismiss: () -> Unit,
    onAdd: (ReminderSpec) -> Unit,
) {
    var anchor by rememberSaveable { mutableStateOf(anchors.first()) }
    val isTimed = timed(anchor)
    var preset by rememberSaveable(isTimed) { mutableIntStateOf(if (isTimed) 10 else 0) }
    var amount by rememberSaveable(isTimed) { mutableStateOf("") }
    var unit by rememberSaveable(isTimed) { mutableIntStateOf(1) }
    var atMinute by rememberSaveable { mutableIntStateOf(defaultMinute) }
    var important by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    val customValue = amount.toIntOrNull()?.takeIf { it >= 0 }
    val offset: Int? =
        when {
            preset != CUSTOM && isTimed -> preset
            preset != CUSTOM -> preset * MINUTES_PER_DAY
            customValue == null -> null
            isTimed -> customValue * unit
            else -> customValue * MINUTES_PER_DAY
        }?.takeIf { it <= ReminderSpec.MAX_OFFSET_MINUTES }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reminder_dialog_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                if (anchors.size > 1) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        anchors.forEachIndexed { index, choice ->
                            SegmentedButton(
                                selected = choice == anchor,
                                onClick = { anchor = choice },
                                shape = SegmentedButtonDefaults.itemShape(index, anchors.size),
                                label = { Text(ReminderLabels.anchorLabel(choice)) },
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
                ) {
                    val presets = if (isTimed) TIMED_PRESETS else DAY_PRESETS
                    presets.forEach { value ->
                        val spec = ReminderSpec(anchor, if (isTimed) value else value * MINUTES_PER_DAY, atMinute)
                        val label = ReminderLabels.describe(spec, isTimed, defaultMinute)
                        FilterChip(
                            selected = preset == value,
                            onClick = { preset = value },
                            label = { Text(if (isTimed) label else label.substringBefore(" alle ")) },
                        )
                    }
                    FilterChip(
                        selected = preset == CUSTOM,
                        onClick = { preset = CUSTOM },
                        label = { Text(stringResource(Res.string.reminder_custom)) },
                    )
                }
                if (preset == CUSTOM) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { text -> amount = text.filter(Char::isDigit).take(4) },
                        label = {
                            Text(
                                stringResource(
                                    if (isTimed) Res.string.reminder_amount else Res.string.reminder_days_before,
                                ),
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = amount.isNotEmpty() && offset == null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isTimed) {
                        val labels =
                            listOf(
                                stringResource(Res.string.reminder_unit_minutes),
                                stringResource(Res.string.reminder_unit_hours),
                                stringResource(Res.string.reminder_unit_days),
                            )
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            UNITS.forEachIndexed { index, value ->
                                SegmentedButton(
                                    selected = unit == value,
                                    onClick = { unit = value },
                                    shape = SegmentedButtonDefaults.itemShape(index, UNITS.size),
                                    label = { Text(labels[index]) },
                                )
                            }
                        }
                    }
                }
                if (!isTimed) {
                    TextButton(onClick = { pickingTime = true }) {
                        Text(stringResource(Res.string.reminder_at, ReminderLabels.clock(atMinute)))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.reminder_important), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(Res.string.reminder_important_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = important, onCheckedChange = { important = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = offset != null,
                onClick = {
                    val value = offset ?: return@TextButton
                    onAdd(ReminderSpec(anchor, value, atMinute.takeIf { !isTimed }, important))
                },
            ) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )

    if (pickingTime) {
        TimePickDialog(
            title = stringResource(Res.string.reminder_time),
            initial = timeOfDay(atMinute),
            onDismiss = { pickingTime = false },
            onConfirm = {
                atMinute = it.minuteOfDay()
                pickingTime = false
            },
        )
    }
}
