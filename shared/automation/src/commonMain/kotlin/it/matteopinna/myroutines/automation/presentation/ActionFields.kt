package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.action_important
import it.matteopinna.myroutines.automation.resources.action_no_choices
import it.matteopinna.myroutines.automation.resources.action_text_message
import it.matteopinna.myroutines.automation.resources.action_text_title
import it.matteopinna.myroutines.automation.resources.automation_remove
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** One action: its type, the text it needs, the thing it points at. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionFields(
    action: AutomationAction,
    viewModel: AutomationViewModel,
    onChange: (AutomationAction) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            // The type of day is no longer a thing to set; an old automation keeps showing what it does.
            AutomationActionType.entries.filter { it != AutomationActionType.SET_PROFILE }.forEach { type ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = type == action.type,
                    onClick = { onChange(action.copy(type = type, targetId = "")) },
                    label = { Text(stringResource(type.label())) },
                )
            }
            TextButton(onClick = onRemove) { Text(stringResource(Res.string.automation_remove)) }
        }
        if (action.type.needsText) {
            OutlinedTextField(
                value = action.text,
                onValueChange = { onChange(action.copy(text = it)) },
                label = {
                    val label =
                        if (action.type ==
                            AutomationActionType.NOTIFY
                        ) {
                            Res.string.action_text_message
                        } else {
                            Res.string.action_text_title
                        }
                    Text(stringResource(label))
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (action.type == AutomationActionType.NOTIFY) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = action.important,
                onClick = { onChange(action.copy(important = !action.important)) },
                label = { Text(stringResource(Res.string.action_important)) },
            )
        }
        if (action.type.needsTarget) TargetChoice(action, viewModel, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetChoice(
    action: AutomationAction,
    viewModel: AutomationViewModel,
    onChange: (AutomationAction) -> Unit,
) {
    val choices by remember(action.type) { viewModel.choices(action.type) }.collectAsState(emptyList())
    if (choices.isEmpty()) {
        Text(
            stringResource(Res.string.action_no_choices),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        choices.forEach { choice ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = action.targetId == choice.id,
                onClick = { onChange(action.copy(targetId = choice.id)) },
                label = { Text(choice.title) },
            )
        }
    }
}
