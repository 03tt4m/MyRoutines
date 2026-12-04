package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.data.defaultTitle
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.delete
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.forgotten_fine
import it.matteopinna.myroutines.feature.timer.resources.forgotten_pick_end
import it.matteopinna.myroutines.feature.timer.resources.forgotten_text
import it.matteopinna.myroutines.feature.timer.resources.forgotten_title
import it.matteopinna.myroutines.feature.timer.resources.interruptions_count
import it.matteopinna.myroutines.feature.timer.resources.log_paused
import it.matteopinna.myroutines.feature.timer.resources.mode_custom
import it.matteopinna.myroutines.feature.timer.resources.mode_gym
import it.matteopinna.myroutines.feature.timer.resources.mode_programming
import it.matteopinna.myroutines.feature.timer.resources.mode_reading
import it.matteopinna.myroutines.feature.timer.resources.mode_routine
import it.matteopinna.myroutines.feature.timer.resources.mode_study
import it.matteopinna.myroutines.feature.timer.resources.mode_work
import it.matteopinna.myroutines.feature.timer.resources.mode_writing
import it.matteopinna.myroutines.feature.timer.resources.other_timer_discard
import it.matteopinna.myroutines.feature.timer.resources.other_timer_stop_last
import it.matteopinna.myroutines.feature.timer.resources.other_timer_stop_now
import it.matteopinna.myroutines.feature.timer.resources.other_timer_text
import it.matteopinna.myroutines.feature.timer.resources.other_timer_title
import it.matteopinna.myroutines.feature.timer.resources.preset_auto_break
import it.matteopinna.myroutines.feature.timer.resources.preset_auto_break_hint
import it.matteopinna.myroutines.feature.timer.resources.preset_auto_work
import it.matteopinna.myroutines.feature.timer.resources.preset_auto_work_hint
import it.matteopinna.myroutines.feature.timer.resources.preset_cycles
import it.matteopinna.myroutines.feature.timer.resources.preset_edit_title
import it.matteopinna.myroutines.feature.timer.resources.preset_long_break
import it.matteopinna.myroutines.feature.timer.resources.preset_mode
import it.matteopinna.myroutines.feature.timer.resources.preset_name
import it.matteopinna.myroutines.feature.timer.resources.preset_new_title
import it.matteopinna.myroutines.feature.timer.resources.preset_short_break
import it.matteopinna.myroutines.feature.timer.resources.preset_work
import it.matteopinna.myroutines.feature.timer.resources.save
import it.matteopinna.myroutines.feature.timer.resources.summary_hide
import it.matteopinna.myroutines.feature.timer.resources.summary_title
import it.matteopinna.myroutines.feature.timer.resources.summary_worked
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal fun FocusMode.label(): StringResource =
    when (this) {
        FocusMode.STUDY -> Res.string.mode_study
        FocusMode.PROGRAMMING -> Res.string.mode_programming
        FocusMode.READING -> Res.string.mode_reading
        FocusMode.WRITING -> Res.string.mode_writing
        FocusMode.WORK -> Res.string.mode_work
        FocusMode.GYM -> Res.string.mode_gym
        FocusMode.ROUTINE -> Res.string.mode_routine
        FocusMode.CUSTOM -> Res.string.mode_custom
    }

/** Creates a preset ([initial] null) or edits one. Durations move in steps so no keyboard is needed. */
@Composable
internal fun PresetDialog(
    initial: TimerPreset?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (TimerPreset) -> Unit,
    onDelete: (TimerPreset) -> Unit,
) {
    var preset by remember {
        mutableStateOf(initial ?: TimerPreset("", "", FocusMode.CUSTOM, 25, 5, 15, 4))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial ==
                        null
                    ) {
                        Res.string.preset_new_title
                    } else {
                        Res.string.preset_edit_title
                    },
                ),
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                OutlinedTextField(
                    value = preset.name,
                    onValueChange = { preset = preset.copy(name = it) },
                    label = { Text(stringResource(Res.string.preset_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ModeSelector(preset.mode) { preset = preset.copy(mode = it) }
                Stepper(Res.string.preset_work, preset.workMinutes, step = 5) { preset = preset.copy(workMinutes = it) }
                Stepper(Res.string.preset_short_break, preset.shortBreakMinutes, step = 1) {
                    preset = preset.copy(shortBreakMinutes = it)
                }
                Stepper(Res.string.preset_long_break, preset.longBreakMinutes, step = 5) {
                    preset = preset.copy(longBreakMinutes = it)
                }
                Stepper(Res.string.preset_cycles, preset.cycles, step = 1, max = TimerPreset.MAX_CYCLES, unit = false) {
                    preset = preset.copy(cycles = it)
                }
                ToggleRow(Res.string.preset_auto_break, Res.string.preset_auto_break_hint, preset.autoStartBreak) {
                    preset = preset.copy(autoStartBreak = it)
                }
                ToggleRow(Res.string.preset_auto_work, Res.string.preset_auto_work_hint, preset.autoStartWork) {
                    preset = preset.copy(autoStartWork = it)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(preset) }, enabled = preset.validate() == null) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            Row {
                if (initial != null && canDelete) {
                    TextButton(onClick = { onDelete(initial) }) {
                        Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
}

@Composable
private fun ModeSelector(mode: FocusMode, onSelected: (FocusMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "${stringResource(Res.string.preset_mode)}: ${stringResource(mode.label())}",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FocusMode.entries.forEach { option ->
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

@Composable
private fun Stepper(
    label: StringResource,
    value: Int,
    step: Int,
    max: Int = TimerPreset.MAX_MINUTES,
    unit: Boolean = true,
    onChange: (Int) -> Unit,
) {
    val title = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = { onChange((value - step).coerceAtLeast(1)) },
            modifier = Modifier.semantics { contentDescription = "$title −$step" },
        ) { Text("−", style = MaterialTheme.typography.titleMedium) }
        Text(
            if (unit) "$value min" else "$value",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        FilledTonalIconButton(
            onClick = { onChange((value + step).coerceAtMost(max)) },
            modifier = Modifier.semantics { contentDescription = "$title +$step" },
        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
    }
}

@Composable
private fun ToggleRow(title: StringResource, hint: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Right after a session: how it went, in two taps (spec §6 Session summary, Early finish). */
@Composable
internal fun SummaryDialog(
    activity: Activity,
    onSave: (ActivityOutcome, String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var outcome by remember(activity.id) { mutableStateOf(activity.outcome) }
    var notes by remember(activity.id) { mutableStateOf(activity.notes) }
    var hide by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.summary_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                Text(activity.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.summary_worked, durationText(activity.duration)),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val details =
                    buildList {
                        if (activity.pause >=
                            1.minutes
                        ) {
                            add(stringResource(Res.string.log_paused, durationText(activity.pause)))
                        }
                        if (activity.interruptions > 0) {
                            add(
                                pluralStringResource(
                                    Res.plurals.interruptions_count,
                                    activity.interruptions,
                                    activity.interruptions,
                                ),
                            )
                        }
                    }
                if (details.isNotEmpty()) {
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutcomeSelector(outcome, onSelected = { outcome = it })
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hide, onCheckedChange = { hide = it })
                    Text(stringResource(Res.string.summary_hide), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(outcome, notes, hide) },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Shown when a timer has been running or paused for too long: the user decides, the app never guesses. */
@Composable
internal fun ForgottenTimerCard(
    session: TimerSession,
    now: Instant,
    onEndAt: (LocalTime) -> Unit,
    onFine: () -> Unit,
) {
    val zone = koinInject<ZoneProvider>().current()
    var picking by remember { mutableStateOf(false) }
    TimerCard {
        Text(
            stringResource(Res.string.forgotten_title),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.semanticColors.warning,
        )
        Text(
            stringResource(
                Res.string.forgotten_text,
                timeText(session.startedAt, zone),
                durationText(now - session.startedAt),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilledTonalButton(onClick = { picking = true }) { Text(stringResource(Res.string.forgotten_pick_end)) }
            TextButton(onClick = onFine) { Text(stringResource(Res.string.forgotten_fine)) }
        }
    }
    if (picking) {
        // The last command is the earliest valid end, so it is the most likely answer.
        val initial = session.lastEventAt.toLocalDateTime(zone).time
        TimePickDialog(
            title = stringResource(Res.string.forgotten_pick_end),
            initial = initial,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onEndAt(it)
            },
        )
    }
}

/**
 * Another session still open after offline starts on two devices (ADR 0009). It is never ended by itself:
 * the user stops it at its last command (no time added), now, or throws it away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OtherTimerCard(
    session: TimerSession,
    onStopAtLast: () -> Unit,
    onStopNow: () -> Unit,
    onDiscard: () -> Unit,
) {
    val zone = koinInject<ZoneProvider>().current()
    TimerCard {
        Text(
            stringResource(Res.string.other_timer_title),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.semanticColors.warning,
        )
        Text(
            stringResource(
                Res.string.other_timer_text,
                session.title.ifBlank { session.kind.defaultTitle() },
                timeText(session.startedAt, zone),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilledTonalButton(onClick = onStopAtLast) { Text(stringResource(Res.string.other_timer_stop_last)) }
            TextButton(onClick = onStopNow) { Text(stringResource(Res.string.other_timer_stop_now)) }
            TextButton(onClick = onDiscard) { Text(stringResource(Res.string.other_timer_discard)) }
        }
    }
}
