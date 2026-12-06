package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.end_series
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_intervals
import it.matteopinna.myroutines.feature.timer.resources.mode_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.start
import it.matteopinna.myroutines.feature.timer.resources.start_next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.what_are_you_doing
import org.jetbrains.compose.resources.stringResource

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

@Composable
internal fun SetupCard(
    state: TimerUiState,
    actions: TimerSetupActions,
    onEditPreset: (TimerPreset?) -> Unit,
    onStart: () -> Unit,
) {
    val setup = state.setup
    TimerCard {
        val modes =
            listOf(
                TimerMode.POMODORO to Res.string.mode_pomodoro,
                TimerMode.INTERVALS to Res.string.mode_intervals,
                TimerMode.STOPWATCH to Res.string.mode_stopwatch,
                TimerMode.COUNTDOWN to Res.string.mode_countdown,
            )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = setup.mode == mode,
                    onClick = { actions.selectMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                ) { Text(stringResource(label), maxLines = 1, style = MaterialTheme.typography.labelMedium) }
            }
        }

        when (setup.mode) {
            TimerMode.POMODORO -> {
                PomodoroFields(state, actions, onEditPreset)
            }

            TimerMode.INTERVALS -> {
                IntervalFields(state, actions, onEditPreset)
            }

            TimerMode.COUNTDOWN -> {
                CountdownFields(setup, actions)
            }

            TimerMode.STOPWATCH -> {}
        }

        OutlinedTextField(
            value = setup.title,
            onValueChange = actions::setTitle,
            label = { Text(stringResource(Res.string.what_are_you_doing)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TaskSelector(selected = setup.task, tasks = state.tasks, onSelected = actions::selectTask)

        val canStart = setup.mode != TimerMode.INTERVALS || state.preset != null
        Button(onClick = onStart, enabled = canStart, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.start), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}
