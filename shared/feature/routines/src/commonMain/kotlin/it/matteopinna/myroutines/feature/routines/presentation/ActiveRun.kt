package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.mode_guided
import it.matteopinna.myroutines.feature.routines.resources.mode_list
import it.matteopinna.myroutines.feature.routines.resources.pause
import it.matteopinna.myroutines.feature.routines.resources.paused
import it.matteopinna.myroutines.feature.routines.resources.progress
import it.matteopinna.myroutines.feature.routines.resources.resume
import it.matteopinna.myroutines.feature.routines.resources.run_save_template
import it.matteopinna.myroutines.feature.routines.resources.run_template_apply
import it.matteopinna.myroutines.feature.routines.resources.run_template_changed
import it.matteopinna.myroutines.feature.routines.resources.run_template_hint
import it.matteopinna.myroutines.feature.routines.resources.run_template_keep
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private const val TICK_MS = 1_000L

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TemplateChangedBanner(onApply: () -> Unit, onKeep: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.secondaryContainer)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            stringResource(Res.string.run_template_changed),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSecondaryContainer,
        )
        Text(
            stringResource(Res.string.run_template_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSecondaryContainer,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = onApply) { Text(stringResource(Res.string.run_template_apply)) }
            TextButton(onClick = onKeep) { Text(stringResource(Res.string.run_template_keep)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveRun(
    run: RoutineRun,
    now: Instant,
    viewModel: RunViewModel,
    canSaveTemplate: Boolean,
    onFinish: () -> Unit,
    onAbandon: () -> Unit,
    onSaveTemplate: () -> Unit,
) {
    var guided by rememberSaveable { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
        Text(
            stringResource(Res.string.progress, run.doneCount, run.stepCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (run.stepCount > 0) {
            LinearProgressIndicator(
                progress = { run.doneCount.toFloat() / run.stepCount },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = guided,
                onClick = { guided = true },
                label = { Text(stringResource(Res.string.mode_guided)) },
            )
            FilterChip(
                selected = !guided,
                onClick = { guided = false },
                label = { Text(stringResource(Res.string.mode_list)) },
            )
            Spacer(Modifier.weight(1f))
            if (run.state == RunState.PAUSED) {
                FilledTonalButton(onClick = viewModel::resume) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text(stringResource(Res.string.resume), Modifier.padding(start = 8.dp))
                }
            } else {
                TextButton(onClick = viewModel::pause) { Text(stringResource(Res.string.pause)) }
            }
        }
        if (run.state == RunState.PAUSED) {
            Text(stringResource(Res.string.paused), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (guided) {
            GuidedStep(
                run = run,
                now = now,
                onDone = { viewModel.setStep(it, StepState.DONE) },
                onSkip = { viewModel.setStep(it, StepState.SKIPPED) },
                onFinish = onFinish,
            )
        } else {
            StepList(
                run,
                StepActions(
                    onToggle = viewModel::toggle,
                    onSkip = { viewModel.setStep(it, StepState.SKIPPED) },
                    onMove = viewModel::moveStep,
                    onRemove = viewModel::removeStep,
                ),
                enabled = true,
            )
        }
        AddStepField(onAdd = viewModel::addStep)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        ) {
            Button(onClick = onFinish) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(stringResource(Res.string.finish), Modifier.padding(start = 8.dp))
            }
            if (canSaveTemplate) {
                OutlinedButton(onClick = onSaveTemplate) { Text(stringResource(Res.string.run_save_template)) }
            }
            TextButton(onClick = onAbandon) { Text(stringResource(Res.string.abandon)) }
        }
    }
}

@Composable
internal fun rememberNow(ticking: Boolean, now: () -> Instant): Instant {
    var current by remember { mutableStateOf(now()) }
    LaunchedEffect(ticking) {
        current = now()
        while (ticking) {
            delay(TICK_MS)
            current = now()
        }
    }
    return current
}
