package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.add_phase
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.editor_new_step
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.phase
import it.matteopinna.myroutines.feature.routines.resources.step_minutes_none
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_STEP = 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StepEditor(
    step: RoutineStep,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onChange: (RoutineStep) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (step.isPhase) colors.secondaryContainer else colors.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val phaseLabel: (@Composable () -> Unit)? =
            if (step.isPhase) {
                { Text(stringResource(Res.string.phase)) }
            } else {
                null
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = step.title,
                onValueChange = { onChange(step.copy(title = it)) },
                label = phaseLabel,
                textStyle =
                    if (step.isPhase) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.move_up))
            }
            IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.move_down))
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (!step.isPhase) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                RequirementChips(step.requirement) { onChange(step.copy(requirement = it)) }
                MinutesStepper(step.minutes) { onChange(step.copy(minutes = it)) }
                Variant.entries.forEach { variant ->
                    FilterChip(
                        selected = variant in step.variants,
                        onClick = {
                            val variants =
                                if (variant in
                                    step.variants
                                ) {
                                    step.variants - variant
                                } else {
                                    step.variants + variant
                                }
                            onChange(step.copy(variants = variants))
                        },
                        label = { Text(stringResource(variant.label())) },
                    )
                }
            }
        }
    }
}

/** Minutes move in steps of 5 (1 below 5); "nessuna stima" below the minimum. */
@Composable
private fun MinutesStepper(minutes: Int?, onChange: (Int?) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = {
            onChange(
                when {
                    minutes == null -> null
                    minutes <= 1 -> null
                    minutes <= MINUTES_STEP -> minutes - 1
                    else -> minutes - MINUTES_STEP
                },
            )
        }) { Text("−") }
        Text(
            minutes?.let(::minutesText) ?: stringResource(Res.string.step_minutes_none),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = {
            onChange(
                when {
                    minutes == null -> 1
                    minutes < MINUTES_STEP -> minutes + 1
                    else -> (minutes + MINUTES_STEP).coerceAtMost(Routine.MAX_STEP_MINUTES)
                },
            )
        }) { Text("+") }
    }
}

@Composable
internal fun NewStepRow(onAdd: (String, Boolean) -> Unit) {
    var text by remember { mutableStateOf("") }
    val add = { phase: Boolean ->
        onAdd(text, phase)
        text = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(stringResource(Res.string.editor_new_step)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add(false) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { add(false) }, enabled = text.isNotBlank()) { Text(stringResource(Res.string.add_step)) }
            OutlinedButton(
                onClick = { add(true) },
                enabled = text.isNotBlank(),
            ) { Text(stringResource(Res.string.add_phase)) }
        }
    }
}
