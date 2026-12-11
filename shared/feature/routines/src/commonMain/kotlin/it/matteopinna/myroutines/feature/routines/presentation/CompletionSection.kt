package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Criterion
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.completion_all
import it.matteopinna.myroutines.feature.routines.resources.completion_any
import it.matteopinna.myroutines.feature.routines.resources.completion_manual
import it.matteopinna.myroutines.feature.routines.resources.completion_quantity
import it.matteopinna.myroutines.feature.routines.resources.completion_quantity_target
import it.matteopinna.myroutines.feature.routines.resources.completion_quantity_unit
import it.matteopinna.myroutines.feature.routines.resources.completion_result
import it.matteopinna.myroutines.feature.routines.resources.completion_result_goal
import it.matteopinna.myroutines.feature.routines.resources.completion_steps
import it.matteopinna.myroutines.feature.routines.resources.completion_target
import it.matteopinna.myroutines.feature.routines.resources.completion_time
import it.matteopinna.myroutines.feature.routines.resources.completion_title
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_TARGET = 15
private const val TARGET_STEP = 5
private const val MAX_DIGITS = 7

/** Spec §4 Completion criteria: pick one or more, then whether all of them are needed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletionSection(routine: Routine, onUpdate: ((Routine) -> Routine) -> Unit) {
    val rule = routine.completion
    CardTitle(stringResource(Res.string.completion_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Criterion.entries.forEach { criterion ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = criterion in rule.criteria,
                onClick = { onUpdate { it.toggling(criterion) } },
                label = { Text(stringResource(criterion.label())) },
            )
        }
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = rule.criteria.isEmpty(),
            onClick = { onUpdate { it.copy(completion = CompletionRule.MANUAL) } },
            label = { Text(stringResource(Res.string.completion_manual)) },
        )
    }
    if (rule.criteria.size > 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            listOf(false to Res.string.completion_all, true to Res.string.completion_any).forEach { (anyOf, label) ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = rule.anyOf == anyOf,
                    onClick = { onUpdate { it.copy(completion = it.completion.copy(anyOf = anyOf)) } },
                    label = { Text(stringResource(label)) },
                )
            }
        }
    }
    CriteriaTargets(routine, onUpdate)
}

@Composable
private fun CriteriaTargets(routine: Routine, onUpdate: ((Routine) -> Routine) -> Unit) {
    if (routine.completion.needsMinutes) {
        val minutes = routine.targetMinutes ?: DEFAULT_TARGET
        Stepper(
            text = stringResource(Res.string.completion_target, minutesText(minutes)),
            value = minutes,
            range = 1..Routine.MAX_TARGET_MINUTES,
            step = TARGET_STEP,
            onChange = { value -> onUpdate { it.copy(targetMinutes = value) } },
        )
    }
    if (routine.completion.needsQuantity) {
        OutlinedTextField(
            value = routine.targetQuantity?.toString().orEmpty(),
            onValueChange = { text -> onUpdate { it.copy(targetQuantity = text.asQuantity()) } },
            label = { Text(stringResource(Res.string.completion_quantity_target)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = routine.quantityUnit,
            onValueChange = { text -> onUpdate { it.copy(quantityUnit = text) } },
            label = { Text(stringResource(Res.string.completion_quantity_unit)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (routine.completion.needsResult) {
        OutlinedTextField(
            value = routine.resultGoal,
            onValueChange = { text -> onUpdate { it.copy(resultGoal = text) } },
            label = { Text(stringResource(Res.string.completion_result_goal)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Digits only, short enough to stay a number. */
internal fun String.asQuantity(): Int? = filter { it.isDigit() }.take(MAX_DIGITS).toIntOrNull()

private fun Routine.toggling(criterion: Criterion): Routine {
    val rule = completion.toggle(criterion)
    val minutes = targetMinutes ?: minutesFor(defaultVariant) ?: DEFAULT_TARGET
    return copy(completion = rule, targetMinutes = if (rule.needsMinutes) minutes else targetMinutes)
}

private fun Criterion.label() =
    when (this) {
        Criterion.STEPS -> Res.string.completion_steps
        Criterion.TIME -> Res.string.completion_time
        Criterion.QUANTITY -> Res.string.completion_quantity
        Criterion.RESULT -> Res.string.completion_result
    }
