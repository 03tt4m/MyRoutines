package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.RunVerdict
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.abandon_text
import it.matteopinna.myroutines.feature.routines.resources.abandon_title
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.all_done
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.finish_complete
import it.matteopinna.myroutines.feature.routines.resources.finish_manual
import it.matteopinna.myroutines.feature.routines.resources.finish_partial
import it.matteopinna.myroutines.feature.routines.resources.finish_steps_and_time_missing
import it.matteopinna.myroutines.feature.routines.resources.finish_time_complete
import it.matteopinna.myroutines.feature.routines.resources.finish_time_missing
import it.matteopinna.myroutines.feature.routines.resources.finish_title
import it.matteopinna.myroutines.feature.routines.resources.mode_guided
import it.matteopinna.myroutines.feature.routines.resources.mode_list
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.next_step
import it.matteopinna.myroutines.feature.routines.resources.pause
import it.matteopinna.myroutines.feature.routines.resources.paused
import it.matteopinna.myroutines.feature.routines.resources.progress
import it.matteopinna.myroutines.feature.routines.resources.resume
import it.matteopinna.myroutines.feature.routines.resources.run_ended
import it.matteopinna.myroutines.feature.routines.resources.run_new_step
import it.matteopinna.myroutines.feature.routines.resources.run_remove_step
import it.matteopinna.myroutines.feature.routines.resources.run_save_template
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_text
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_title
import it.matteopinna.myroutines.feature.routines.resources.run_template_apply
import it.matteopinna.myroutines.feature.routines.resources.run_template_changed
import it.matteopinna.myroutines.feature.routines.resources.run_template_hint
import it.matteopinna.myroutines.feature.routines.resources.run_template_keep
import it.matteopinna.myroutines.feature.routines.resources.run_variant_change
import it.matteopinna.myroutines.feature.routines.resources.skip
import it.matteopinna.myroutines.feature.routines.resources.step_done
import it.matteopinna.myroutines.feature.routines.resources.step_left
import it.matteopinna.myroutines.feature.routines.resources.step_over
import it.matteopinna.myroutines.feature.routines.resources.step_skipped
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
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

@Composable
private fun GuidedStep(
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
private data class StepActions(
    val onToggle: (RunStep) -> Unit,
    val onSkip: (RunStep) -> Unit,
    val onMove: (RunStep, Int) -> Unit,
    val onRemove: (RunStep) -> Unit,
) {
    companion object {
        val None = StepActions({}, {}, { _, _ -> }, {})
    }
}

@Composable
private fun StepList(
    run: RoutineRun,
    actions: StepActions,
    enabled: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .padding(vertical = 8.dp),
    ) {
        run.steps.forEachIndexed { index, step ->
            val canMoveUp = enabled && index > 0
            val canMoveDown = enabled && index < run.steps.lastIndex
            if (step.isPhase) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        step.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                    if (enabled) EditButtons(step, canMoveUp, canMoveDown, canRemove = true, actions)
                }
                return@forEachIndexed
            }
            val skipped = step.state == StepState.SKIPPED
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { actions.onToggle(step) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = step.state == StepState.DONE,
                    onCheckedChange = { actions.onToggle(step) },
                    enabled = enabled,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        step.title,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (step.state != StepState.PENDING) TextDecoration.LineThrough else null,
                        color = if (step.state != StepState.PENDING) colors.onSurfaceVariant else colors.onSurface,
                    )
                    val details =
                        buildList {
                            if (step.requirement != Requirement.MANDATORY) add(stringResource(step.requirement.label()))
                            step.minutes?.let { add(minutesText(it)) }
                            if (skipped) add(stringResource(Res.string.step_skipped))
                        }
                    if (details.isNotEmpty()) {
                        Text(
                            details.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                if (enabled && step.requirement.canSkip && step.state == StepState.PENDING) {
                    TextButton(onClick = { actions.onSkip(step) }) { Text(stringResource(Res.string.skip)) }
                }
                if (enabled) {
                    EditButtons(step, canMoveUp, canMoveDown, canRemove = step.state != StepState.DONE, actions)
                }
            }
        }
    }
}

@Composable
private fun EditButtons(
    step: RunStep,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    actions: StepActions,
) {
    IconButton(onClick = { actions.onMove(step, -1) }, enabled = canMoveUp) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.move_up))
    }
    IconButton(onClick = { actions.onMove(step, 1) }, enabled = canMoveDown) {
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.move_down))
    }
    IconButton(onClick = { actions.onRemove(step) }, enabled = canRemove) {
        Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.run_remove_step))
    }
}

@Composable
private fun AddStepField(onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val add = {
        onAdd(text)
        text = ""
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(stringResource(Res.string.run_new_step)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) add() }),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = add, enabled = text.isNotBlank()) { Text(stringResource(Res.string.add_step)) }
    }
}

@Composable
private fun FinishDialog(
    run: RoutineRun,
    verdict: RunVerdict,
    rule: CompletionRule,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var notes by remember(run.id) { mutableStateOf(run.notes) }
    val missingTime =
        minutesText(
            verdict.missingTime.inWholeMinutes
                .toInt()
                .coerceAtLeast(1),
        )
    val message =
        when {
            rule == CompletionRule.MANUAL -> {
                stringResource(Res.string.finish_manual)
            }

            verdict.missingSteps > 0 && verdict.missingTime > Duration.ZERO -> {
                stringResource(Res.string.finish_steps_and_time_missing, verdict.missingSteps, missingTime)
            }

            verdict.missingSteps > 0 -> {
                stringResource(Res.string.finish_partial, verdict.missingSteps)
            }

            verdict.missingTime > Duration.ZERO -> {
                stringResource(Res.string.finish_time_missing, missingTime)
            }

            rule == CompletionRule.TIME -> {
                stringResource(Res.string.finish_time_complete)
            }

            else -> {
                stringResource(Res.string.finish_complete)
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.finish_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(message)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.editor_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(notes) }) { Text(stringResource(Res.string.finish)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
