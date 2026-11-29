package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.RunVerdict
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.all_done
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.finish_complete
import it.matteopinna.myroutines.feature.routines.resources.finish_manual
import it.matteopinna.myroutines.feature.routines.resources.finish_partial
import it.matteopinna.myroutines.feature.routines.resources.finish_steps_and_time_missing
import it.matteopinna.myroutines.feature.routines.resources.finish_time_complete
import it.matteopinna.myroutines.feature.routines.resources.finish_time_missing
import it.matteopinna.myroutines.feature.routines.resources.finish_title
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.next_step
import it.matteopinna.myroutines.feature.routines.resources.run_new_step
import it.matteopinna.myroutines.feature.routines.resources.run_remove_step
import it.matteopinna.myroutines.feature.routines.resources.skip
import it.matteopinna.myroutines.feature.routines.resources.step_done
import it.matteopinna.myroutines.feature.routines.resources.step_left
import it.matteopinna.myroutines.feature.routines.resources.step_over
import it.matteopinna.myroutines.feature.routines.resources.step_skipped
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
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

@Composable
internal fun StepList(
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
internal fun AddStepField(onAdd: (String) -> Unit) {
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
internal fun FinishDialog(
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
internal fun ConfirmDialog(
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
