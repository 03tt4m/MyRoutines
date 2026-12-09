package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.presentation.editor.label
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.state_reason_hint
import it.matteopinna.myroutines.feature.tasks.resources.state_reason_label
import it.matteopinna.myroutines.feature.tasks.resources.state_reason_save
import it.matteopinna.myroutines.feature.tasks.resources.state_reason_skip
import it.matteopinna.myroutines.feature.tasks.resources.state_reason_title
import org.jetbrains.compose.resources.stringResource

/**
 * Shown by every screen that changes a task state, when the new state is CANCELLED, SUSPENDED or
 * ARCHIVED: the user may give an optional reason, or skip it (spec §3).
 */
@Composable
fun StateReasonDialog(actions: TaskActions) {
    val request by actions.stateReasonRequest.collectAsStateWithLifecycle()
    val current = request ?: return
    var reason by rememberSaveable(current.task.id, current.state.name) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = actions::dismissStateReason,
        title = { Text(stringResource(Res.string.state_reason_title, stringResource(current.state.label()))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(stringResource(Res.string.state_reason_hint))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(MAX_REASON) },
                    label = { Text(stringResource(Res.string.state_reason_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { actions.confirmStateReason(reason) }) {
                Text(stringResource(Res.string.state_reason_save))
            }
        },
        dismissButton = {
            TextButton(onClick = actions::dismissStateReason) { Text(stringResource(Res.string.state_reason_skip)) }
        },
    )
}

private const val MAX_REASON = 200
