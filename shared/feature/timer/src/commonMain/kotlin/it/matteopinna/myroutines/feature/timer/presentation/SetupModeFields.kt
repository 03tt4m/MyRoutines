package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.IntervalPlan
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.countdown_minutes
import it.matteopinna.myroutines.feature.timer.resources.less_time
import it.matteopinna.myroutines.feature.timer.resources.more_time
import it.matteopinna.myroutines.feature.timer.resources.plan_summary
import it.matteopinna.myroutines.feature.timer.resources.plan_summary_progressive
import it.matteopinna.myroutines.feature.timer.resources.plan_total
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_summary
import org.jetbrains.compose.resources.stringResource

private val QUICK_MINUTES = listOf(5, 10, 15, 25, 45, 60)

private const val STEP_MINUTES = 5

@Composable
internal fun PomodoroFields(
    state: TimerUiState,
    actions: TimerSetupActions,
    onEditPreset: (TimerPreset?) -> Unit,
) {
    PresetPicker(state.modePresets, state.preset, actions::selectPreset, onEditPreset)
    val pomodoro = (state.preset ?: TimerPreset.BUILT_IN.first()).settings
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

/** Interval and progressive presets: pick one, read what it does. The scheme itself is edited in the preset. */
@Composable
internal fun IntervalFields(
    state: TimerUiState,
    actions: TimerSetupActions,
    onEditPreset: (TimerPreset?) -> Unit,
) {
    PresetPicker(state.modePresets, state.preset, actions::selectPreset, onEditPreset)
    val plan = state.preset?.plan ?: return
    Text(
        planSummary(plan),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun planSummary(plan: IntervalPlan): String {
    val total = stringResource(Res.string.plan_total, shortDurationText(plan.total))
    val scheme =
        if (plan.isProgressive) {
            stringResource(
                Res.string.plan_summary_progressive,
                plan.rounds,
                shortDurationText(plan.workSeconds),
                shortDurationText(plan.stepSeconds),
                shortDurationText(plan.restSeconds),
            )
        } else {
            stringResource(
                Res.string.plan_summary,
                plan.rounds,
                shortDurationText(plan.workSeconds),
                shortDurationText(plan.restSeconds),
            )
        }
    return "$scheme $total"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CountdownFields(setup: TimerSetup, actions: TimerSetupActions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val lessTime = stringResource(Res.string.less_time)
        FilledTonalIconButton(
            onClick = { actions.setCountdownMinutes(setup.countdownMinutes - STEP_MINUTES) },
            modifier = Modifier.semantics { contentDescription = lessTime },
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            stringResource(Res.string.countdown_minutes, setup.countdownMinutes),
            style = MaterialTheme.typography.headlineMedium,
        )
        FilledTonalIconButton(onClick = { actions.setCountdownMinutes(setup.countdownMinutes + STEP_MINUTES) }) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.more_time))
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        QUICK_MINUTES.forEach { minutes ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = setup.countdownMinutes == minutes,
                onClick = { actions.setCountdownMinutes(minutes) },
                label = { Text(stringResource(Res.string.countdown_minutes, minutes)) },
            )
        }
    }
    SoundSelector(setup.countdownSound, actions::setCountdownSound)
}
