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
import it.matteopinna.myroutines.feature.tasks.resources.bypass_confirm
import it.matteopinna.myroutines.feature.tasks.resources.bypass_reason
import it.matteopinna.myroutines.feature.tasks.resources.bypass_text
import it.matteopinna.myroutines.feature.tasks.resources.bypass_title_criteria
import it.matteopinna.myroutines.feature.tasks.resources.bypass_title_recommended
import it.matteopinna.myroutines.feature.tasks.resources.bypass_title_strict
import it.matteopinna.myroutines.feature.tasks.resources.bypass_unmet
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import org.jetbrains.compose.resources.stringResource

/** Shown by every screen that completes tasks, while [actions] waits for the user's confirmation. */
@Composable
fun BypassDialog(actions: TaskActions) {
    val request by actions.bypass.collectAsStateWithLifecycle()
    val current = request ?: return
    var reason by rememberSaveable(current.task.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = actions::dismissBypass,
        title = {
            Text(
                stringResource(
                    when {
                        current.strict -> Res.string.bypass_title_strict
                        current.unmet.isNotEmpty() -> Res.string.bypass_title_criteria
                        else -> Res.string.bypass_title_recommended
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                if (current.waitingFor.isNotEmpty()) {
                    Text(stringResource(Res.string.bypass_text, current.waitingFor.joinToString(", ")))
                }
                if (current.unmet.isNotEmpty()) {
                    val names = current.unmet.map { stringResource(it.label()) }
                    Text(stringResource(Res.string.bypass_unmet, names.joinToString(", ")))
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(MAX_REASON) },
                    label = { Text(stringResource(Res.string.bypass_reason)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { actions.confirmBypass(reason) }) { Text(stringResource(Res.string.bypass_confirm)) }
        },
        dismissButton = { TextButton(onClick = actions::dismissBypass) { Text(stringResource(Res.string.cancel)) } },
    )
}

private const val MAX_REASON = 200
