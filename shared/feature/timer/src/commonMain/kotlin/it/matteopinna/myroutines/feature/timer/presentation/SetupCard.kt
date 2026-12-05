package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.countdown_minutes
import it.matteopinna.myroutines.feature.timer.resources.end_series
import it.matteopinna.myroutines.feature.timer.resources.less_time
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.more_time
import it.matteopinna.myroutines.feature.timer.resources.next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_summary
import it.matteopinna.myroutines.feature.timer.resources.start
import it.matteopinna.myroutines.feature.timer.resources.start_next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.what_are_you_doing
import org.jetbrains.compose.resources.stringResource

private val QUICK_MINUTES = listOf(5, 10, 15, 25, 45, 60)

private const val STEP_MINUTES = 5

@Composable
internal fun NextPomodoroCard(
    next: NextPomodoro,
    cycle: Int,
    pomodoro: PomodoroSettings,
    onStart: () -> Unit,
    onEndSeries: () -> Unit,
) {
    TimerCard {
        Text(
            stringResource(Res.string.next_pomodoro, pomodoro.cycleInSet(cycle), pomodoro.cyclesBeforeLongBreak),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (next.title.isNotBlank()) Text(next.title, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = onStart) { Text(stringResource(Res.string.start_next_pomodoro)) }
            TextButton(onClick = onEndSeries) { Text(stringResource(Res.string.end_series)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupCard(
    setup: TimerSetup,
    tasks: List<TaskOption>,
    presets: List<TimerPreset>,
    preset: TimerPreset?,
    onPresetSelected: (TimerPreset) -> Unit,
    onEditPreset: (TimerPreset?) -> Unit,
    onModeSelected: (TimerMode) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onTitleChange: (String) -> Unit,
    onTaskSelected: (TaskOption?) -> Unit,
    onStart: () -> Unit,
) {
    TimerCard {
        val modes =
            listOf(
                TimerMode.POMODORO to Res.string.mode_pomodoro,
                TimerMode.STOPWATCH to Res.string.mode_stopwatch,
                TimerMode.COUNTDOWN to Res.string.mode_countdown,
            )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = setup.mode == mode,
                    onClick = { onModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                ) { Text(stringResource(label), maxLines = 1) }
            }
        }

        when (setup.mode) {
            TimerMode.POMODORO -> {
                PresetPicker(presets, preset, onPresetSelected, onEditPreset)
                val pomodoro = (preset ?: TimerPreset.BUILT_IN.first()).settings
                Text(
                    stringResource(
                        Res.string.pomodoro_summary,
                        pomodoro.work.inWholeMinutes.toInt(),
                        pomodoro.shortBreak.inWholeMinutes.toInt(),
                        pomodoro.cyclesBeforeLongBreak,
                        pomodoro.longBreak.inWholeMinutes.toInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TimerMode.COUNTDOWN -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val lessTime = stringResource(Res.string.less_time)
                    FilledTonalIconButton(
                        onClick = { onMinutesChange(setup.countdownMinutes - STEP_MINUTES) },
                        modifier = Modifier.semantics { contentDescription = lessTime },
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        stringResource(Res.string.countdown_minutes, setup.countdownMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    FilledTonalIconButton(onClick = { onMinutesChange(setup.countdownMinutes + STEP_MINUTES) }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.more_time))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    QUICK_MINUTES.forEach { minutes ->
                        FilterChip(
                            selected = setup.countdownMinutes == minutes,
                            onClick = { onMinutesChange(minutes) },
                            label = { Text(stringResource(Res.string.countdown_minutes, minutes)) },
                        )
                    }
                }
            }

            TimerMode.STOPWATCH -> {}
        }

        OutlinedTextField(
            value = setup.title,
            onValueChange = onTitleChange,
            label = { Text(stringResource(Res.string.what_are_you_doing)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TaskSelector(selected = setup.task, tasks = tasks, onSelected = onTaskSelected)

        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.start), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}
