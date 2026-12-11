package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunVerdict
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.completion_result_reached
import it.matteopinna.myroutines.feature.routines.resources.finish_complete
import it.matteopinna.myroutines.feature.routines.resources.finish_manual
import it.matteopinna.myroutines.feature.routines.resources.finish_missing
import it.matteopinna.myroutines.feature.routines.resources.finish_missing_result
import it.matteopinna.myroutines.feature.routines.resources.finish_missing_steps
import it.matteopinna.myroutines.feature.routines.resources.finish_missing_time
import it.matteopinna.myroutines.feature.routines.resources.finish_one_is_enough
import it.matteopinna.myroutines.feature.routines.resources.finish_quantity
import it.matteopinna.myroutines.feature.routines.resources.finish_reached
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** Asks only for what the completion rule needs. */
@Composable
internal fun DeclarationFields(
    routine: Routine?,
    declaration: RunDeclaration,
    onChange: (RunDeclaration) -> Unit,
) {
    if (routine?.completion?.needsQuantity == true) {
        OutlinedTextField(
            value = declaration.quantity?.toString().orEmpty(),
            onValueChange = { onChange(declaration.copy(quantity = it.asQuantity())) },
            label = { Text(stringResource(Res.string.finish_quantity, routine.quantityUnit).trim()) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (routine?.completion?.needsResult == true) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = declaration.resultReached == true,
            onClick = { onChange(declaration.copy(resultReached = declaration.resultReached != true)) },
            label = { Text(routine.resultGoal.ifBlank { stringResource(Res.string.completion_result_reached) }) },
        )
    }
}

@Composable
internal fun verdictMessage(
    rule: CompletionRule,
    verdict: RunVerdict,
    routine: Routine?,
): String {
    if (rule.criteria.isEmpty()) return stringResource(Res.string.finish_manual)
    if (verdict.state == RunState.COMPLETED) {
        val text = if (rule == CompletionRule.STEPS) Res.string.finish_complete else Res.string.finish_reached
        return stringResource(text)
    }
    val missing = missingParts(verdict, routine)
    val text = stringResource(Res.string.finish_missing, missing.joinToString(", "))
    return if (rule.anyOf) text + " " + stringResource(Res.string.finish_one_is_enough) else text
}

@Composable
private fun missingParts(verdict: RunVerdict, routine: Routine?): List<String> =
    buildList {
        if (verdict.missingSteps > 0) add(stringResource(Res.string.finish_missing_steps, verdict.missingSteps))
        if (verdict.missingTime > Duration.ZERO) {
            val minutes =
                verdict.missingTime.inWholeMinutes
                    .toInt()
                    .coerceAtLeast(1)
            add(stringResource(Res.string.finish_missing_time, minutesText(minutes)))
        }
        if (verdict.missingQuantity > 0) add("${verdict.missingQuantity} ${routine?.quantityUnit.orEmpty()}".trim())
        if (verdict.missingResult) add(stringResource(Res.string.finish_missing_result))
    }
