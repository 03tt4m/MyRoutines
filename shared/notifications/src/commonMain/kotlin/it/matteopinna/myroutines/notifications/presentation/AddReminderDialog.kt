package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.add
import it.matteopinna.myroutines.notifications.resources.cancel
import it.matteopinna.myroutines.notifications.resources.reminder_at
import it.matteopinna.myroutines.notifications.resources.reminder_dialog_title
import it.matteopinna.myroutines.notifications.resources.reminder_time
import org.jetbrains.compose.resources.stringResource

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
    var repeat by rememberSaveable(stateSaver = RepeatSaver) { mutableStateOf<ReminderRepeat?>(null) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    val customValue = amount.toIntOrNull()?.takeIf { it >= 0 }
    val offset: Int? =
        when {
            preset != CUSTOM_PRESET && isTimed -> preset
            preset != CUSTOM_PRESET -> preset * MINUTES_PER_DAY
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
                AnchorSelector(anchors, anchor) { anchor = it }
                PresetChips(anchor, isTimed, preset, atMinute, defaultMinute) { preset = it }
                if (preset == CUSTOM_PRESET) {
                    CustomOffsetFields(
                        isTimed = isTimed,
                        amount = amount,
                        onAmount = { amount = it },
                        unit = unit,
                        onUnit = { unit = it },
                        invalid = amount.isNotEmpty() && offset == null,
                    )
                }
                if (!isTimed) {
                    TextButton(onClick = { pickingTime = true }) {
                        Text(stringResource(Res.string.reminder_at, ReminderLabels.clock(atMinute)))
                    }
                }
                ImportantReminderRow(important) { important = it }
                RepeatFields(repeat) { repeat = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = offset != null,
                onClick = {
                    val value = offset ?: return@TextButton
                    onAdd(ReminderSpec(anchor, value, atMinute.takeIf { !isTimed }, important, repeat))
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
