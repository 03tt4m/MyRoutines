package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.all_done
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.next_step
import it.matteopinna.myroutines.feature.routines.resources.skip
import it.matteopinna.myroutines.feature.routines.resources.step_done
import it.matteopinna.myroutines.feature.routines.resources.step_left
import it.matteopinna.myroutines.feature.routines.resources.step_over
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

// Steps of a routine run: the guided current step, the list, editing and the closing dialogs.

@Composable
internal fun GuidedStep(
    run: RoutineRun,
    now: Instant,
    onDone: (RunStep) -> Unit,
    onSkip: (RunStep) -> Unit,
    onFinish: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val step = run.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        if (step == null) {
            Text(stringResource(Res.string.all_done), style = MaterialTheme.typography.titleMedium)
            Button(onClick = onFinish) { Text(stringResource(Res.string.finish)) }
        } else {
            CurrentStep(run, step, now, onDone, onSkip)
        }
    }
}

@Composable
private fun CurrentStep(
    run: RoutineRun,
    step: RunStep,
    now: Instant,
    onDone: (RunStep) -> Unit,
    onSkip: (RunStep) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        val index = run.steps.indexOf(step)
        run.steps.take(index).lastOrNull { it.isPhase }?.let { phase ->
            Text(phase.title, style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }
        Text(step.title, style = MaterialTheme.typography.headlineSmall)
        if (step.requirement != Requirement.MANDATORY) {
            Text(
                stringResource(step.requirement.label()),
                style = MaterialTheme.typography.bodySmall,
                color = if (step.requirement == Requirement.RECOMMENDED) colors.primary else colors.onSurfaceVariant,
            )
        }
        step.minutes?.let { minutes ->
            // Guide only: the step time is not saved, the run's time is.
            val end = run.pausedAt ?: now
            val left = minutes.minutes - (end - run.currentStepSince())
            Text(
                if (left.isPositive()) {
                    stringResource(Res.string.step_left, clockText(left))
                } else {
                    stringResource(Res.string.step_over, minutesText(minutes))
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (left.isPositive()) colors.onSurface else AppTheme.semanticColors.warning,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { onDone(step) }) { Text(stringResource(Res.string.step_done)) }
            if (step.requirement.canSkip) {
                OutlinedButton(onClick = { onSkip(step) }) { Text(stringResource(Res.string.skip)) }
            }
        }
        run.steps
            .drop(index + 1)
            .firstOrNull { !it.isPhase && it.state == StepState.PENDING }
            ?.let { next ->
                Text(
                    stringResource(Res.string.next_step, next.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
    }
}

/** What the checklist can do with a step; [None] for a closed run. */
internal data class StepActions(
    val onToggle: (RunStep) -> Unit,
    val onSkip: (RunStep) -> Unit,
    val onMove: (RunStep, Int) -> Unit,
    val onRemove: (RunStep) -> Unit,
) {
    companion object {
        val None = StepActions({}, {}, { _, _ -> }, {})
    }
}
