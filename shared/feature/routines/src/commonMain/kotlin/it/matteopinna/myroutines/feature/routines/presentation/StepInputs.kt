package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.add_phase
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.editor_new_step
import it.matteopinna.myroutines.feature.routines.resources.phase
import it.matteopinna.myroutines.feature.routines.resources.step_minutes_none
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_STEP = 5

/** Minutes move in steps of 5 (1 below 5); "nessuna stima" below the minimum. */
@Composable
internal fun MinutesStepper(minutes: Int?, onChange: (Int?) -> Unit) {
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
