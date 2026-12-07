package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.run_new_step
import it.matteopinna.myroutines.feature.routines.resources.run_remove_step
import it.matteopinna.myroutines.feature.routines.resources.skip
import it.matteopinna.myroutines.feature.routines.resources.step_not_needed
import it.matteopinna.myroutines.feature.routines.resources.step_skipped
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes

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
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = step.state == StepState.DONE, enabled = enabled, role = Role.Checkbox) {
                        actions.onToggle(step)
                    }.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = step.state == StepState.DONE,
                    onCheckedChange = null,
                    enabled = enabled,
                    modifier = Modifier.padding(12.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        step.title,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (step.state != StepState.PENDING) TextDecoration.LineThrough else null,
                        color = if (step.state != StepState.PENDING) colors.onSurfaceVariant else colors.onSurface,
                    )
                    val details = stepDetails(step)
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

/** Requirement, minutes and why the step was left out. */
@Composable
private fun stepDetails(step: RunStep): List<String> =
    buildList {
        if (step.requirement != Requirement.MANDATORY) add(stringResource(step.requirement.label()))
        step.minutes?.let { add(minutesText(it)) }
        if (step.state == StepState.SKIPPED) {
            add(stringResource(if (step.notNeeded) Res.string.step_not_needed else Res.string.step_skipped))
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
