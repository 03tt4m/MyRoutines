package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.abandon_text
import it.matteopinna.myroutines.feature.routines.resources.abandon_title
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.mode_guided
import it.matteopinna.myroutines.feature.routines.resources.mode_list
import it.matteopinna.myroutines.feature.routines.resources.pause
import it.matteopinna.myroutines.feature.routines.resources.paused
import it.matteopinna.myroutines.feature.routines.resources.progress
import it.matteopinna.myroutines.feature.routines.resources.resume
import it.matteopinna.myroutines.feature.routines.resources.run_ended
import it.matteopinna.myroutines.feature.routines.resources.run_save_template
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_text
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_title
import it.matteopinna.myroutines.feature.routines.resources.run_template_apply
import it.matteopinna.myroutines.feature.routines.resources.run_template_changed
import it.matteopinna.myroutines.feature.routines.resources.run_template_hint
import it.matteopinna.myroutines.feature.routines.resources.run_template_keep
import it.matteopinna.myroutines.feature.routines.resources.run_variant_change
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Instant

private const val TICK_MS = 1_000L

/**
 * Runs a routine, guided one step at a time or as a checklist (spec §4 Execution). During the run the
 * variant can change and steps can be added, moved or removed; all of that stays in this run unless
 * "Salva nel modello" writes it back to the template.
 */
@Composable
internal fun RunView(runId: String, onClose: () -> Unit) {
    val viewModel = koinViewModel<RunViewModel>(key = "routine-run-$runId") { parametersOf(runId) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val state = loaded ?: return
    val run = state.run
    var finishing by remember { mutableStateOf(false) }
    var abandoning by remember { mutableStateOf(false) }
    var savingTemplate by remember { mutableStateOf(false) }
    val now = rememberNow(ticking = run.state == RunState.RUNNING, now = viewModel::now)
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Column(Modifier.weight(1f)) {
                Text(run.title, style = MaterialTheme.typography.titleLarge)
                if (run.state.isActive && state.routine != null) {
                    VariantMenu(run.variant, onSelected = viewModel::changeVariant)
                } else {
                    Text(
                        stringResource(run.variant.label()) + " · " + stringResource(run.state.label()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(clockText(run.activeTimeAt(now)), style = MaterialTheme.typography.headlineSmall)
        }

        if (state.templateChanged) {
            TemplateChangedBanner(onApply = viewModel::applyTemplate, onKeep = viewModel::keepVersion)
        }

        if (run.state.isActive) {
            ActiveRun(
                run = run,
                now = now,
                viewModel = viewModel,
                canSaveTemplate = state.routine != null,
                onFinish = { finishing = true },
                onAbandon = { abandoning = true },
                onSaveTemplate = { savingTemplate = true },
            )
        } else {
            Text(stringResource(Res.string.run_ended), style = MaterialTheme.typography.bodyLarge)
            if (run.notes.isNotBlank()) Text(run.notes, style = MaterialTheme.typography.bodyMedium)
            StepList(run, StepActions.None, enabled = false)
        }
        Spacer(Modifier.height(48.dp))
    }

    if (finishing) {
        FinishDialog(
            run = run,
            verdict = run.verdict(state.routine, viewModel.now()),
            rule = state.routine?.completion ?: CompletionRule.STEPS,
            onDismiss = { finishing = false },
            onConfirm = { notes ->
                finishing = false
                viewModel.finish(notes) { onClose() }
            },
        )
    }
    if (abandoning) {
        ConfirmDialog(
            title = stringResource(Res.string.abandon_title),
            text = stringResource(Res.string.abandon_text),
            confirm = stringResource(Res.string.abandon),
            onDismiss = { abandoning = false },
            onConfirm = {
                abandoning = false
                viewModel.abandon(onClose)
            },
        )
    }
    if (savingTemplate) {
        ConfirmDialog(
            title = stringResource(Res.string.run_save_template_title),
            text = stringResource(Res.string.run_save_template_text),
            confirm = stringResource(Res.string.run_save_template),
            onDismiss = { savingTemplate = false },
            onConfirm = {
                savingTemplate = false
                viewModel.saveToTemplate()
            },
        )
    }
}

@Composable
private fun VariantMenu(variant: Variant, onSelected: (Variant) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Text(stringResource(variant.label()) + " · " + stringResource(Res.string.run_variant_change))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Variant.entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(stringResource(entry.label())) },
                    enabled = entry != variant,
                    onClick = {
                        open = false
                        onSelected(entry)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateChangedBanner(onApply: () -> Unit, onKeep: () -> Unit) {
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
private fun ActiveRun(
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
private fun rememberNow(ticking: Boolean, now: () -> Instant): Instant {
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
