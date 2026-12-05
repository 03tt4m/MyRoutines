package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunVerdict
import it.matteopinna.myroutines.feature.routines.resources.Res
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
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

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
