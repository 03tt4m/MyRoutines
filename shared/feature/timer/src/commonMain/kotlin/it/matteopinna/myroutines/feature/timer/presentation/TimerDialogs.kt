package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.IntervalPlan
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.delete
import it.matteopinna.myroutines.feature.timer.resources.mode_custom
import it.matteopinna.myroutines.feature.timer.resources.mode_gym
import it.matteopinna.myroutines.feature.timer.resources.mode_programming
import it.matteopinna.myroutines.feature.timer.resources.mode_reading
import it.matteopinna.myroutines.feature.timer.resources.mode_routine
import it.matteopinna.myroutines.feature.timer.resources.mode_study
import it.matteopinna.myroutines.feature.timer.resources.mode_work
import it.matteopinna.myroutines.feature.timer.resources.mode_writing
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
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
    startAsPlan: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (TimerPreset) -> Unit,
    onDelete: (TimerPreset) -> Unit,
) {
    var preset by remember {
        mutableStateOf(initial ?: newPreset(startAsPlan))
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
                val plan = preset.plan
                if (plan != null) {
                    PlanFields(plan) { preset = preset.copy(plan = it) }
                } else {
                    PomodoroPresetFields(preset) { preset = it }
                }
                SoundSelector(preset.sound) { preset = preset.copy(sound = it) }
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

private const val DEFAULT_WORK = 40
private const val DEFAULT_REST = 20
private const val DEFAULT_ROUNDS = 8

private fun newPreset(plan: Boolean): TimerPreset =
    if (plan) {
        val scheme = IntervalPlan(DEFAULT_WORK, DEFAULT_REST, DEFAULT_ROUNDS)
        TimerPreset.blank(FocusMode.GYM).copy(plan = scheme)
    } else {
        TimerPreset.blank(FocusMode.CUSTOM)
    }

@Composable
private fun PomodoroPresetFields(preset: TimerPreset, onChange: (TimerPreset) -> Unit) {
    Stepper(Res.string.preset_work, preset.workMinutes, step = 5) { onChange(preset.copy(workMinutes = it)) }
    Stepper(Res.string.preset_short_break, preset.shortBreakMinutes, step = 1) {
        onChange(preset.copy(shortBreakMinutes = it))
    }
    Stepper(Res.string.preset_long_break, preset.longBreakMinutes, step = 5) {
        onChange(preset.copy(longBreakMinutes = it))
    }
    Stepper(Res.string.preset_cycles, preset.cycles, step = 1, max = TimerPreset.MAX_CYCLES, unit = false) {
        onChange(preset.copy(cycles = it))
    }
    ToggleRow(Res.string.preset_auto_break, Res.string.preset_auto_break_hint, preset.autoStartBreak) {
        onChange(preset.copy(autoStartBreak = it))
    }
    ToggleRow(Res.string.preset_auto_work, Res.string.preset_auto_work_hint, preset.autoStartWork) {
        onChange(preset.copy(autoStartWork = it))
    }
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
