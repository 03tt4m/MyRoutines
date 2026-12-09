package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_add_action
import it.matteopinna.myroutines.automation.resources.automation_cancel
import it.matteopinna.myroutines.automation.resources.automation_confirm
import it.matteopinna.myroutines.automation.resources.automation_confirm_hint
import it.matteopinna.myroutines.automation.resources.automation_device_hint
import it.matteopinna.myroutines.automation.resources.automation_if
import it.matteopinna.myroutines.automation.resources.automation_name
import it.matteopinna.myroutines.automation.resources.automation_save
import it.matteopinna.myroutines.automation.resources.automation_then
import it.matteopinna.myroutines.automation.resources.automation_when
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Creates or edits a rule: what starts it, the conditions, the actions and whether to ask first. */
@Composable
internal fun RuleEditorDialog(initial: AutomationRule, viewModel: AutomationViewModel, onDismiss: () -> Unit) {
    var rule by remember(initial.id) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.automation_name)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                OutlinedTextField(
                    value = rule.name,
                    onValueChange = { rule = rule.copy(name = it) },
                    label = { Text(stringResource(Res.string.automation_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Section(Res.string.automation_when) {
                    TriggerFields(rule.trigger, viewModel) {
                        rule =
                            rule.copy(trigger = it)
                    }
                }
                Section(
                    Res.string.automation_if,
                ) { ConditionFields(rule.conditions) { rule = rule.copy(conditions = it) } }
                Section(Res.string.automation_then) { ActionList(rule, viewModel) { rule = it } }
                ConfirmRow(rule) { rule = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.save(rule, onSaved = onDismiss) }) {
                Text(stringResource(Res.string.automation_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.automation_cancel)) } },
    )
}

@Composable
private fun Section(title: org.jetbrains.compose.resources.StringResource, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun ActionList(rule: AutomationRule, viewModel: AutomationViewModel, onChange: (AutomationRule) -> Unit) {
    rule.actions.forEachIndexed { index, action ->
        ActionFields(
            action = action,
            viewModel = viewModel,
            onChange = { changed ->
                onChange(rule.copy(actions = rule.actions.toMutableList().apply { set(index, changed) }))
            },
            onRemove = { onChange(rule.copy(actions = rule.actions.filterIndexed { i, _ -> i != index })) },
        )
    }
    OutlinedButton(
        onClick = { onChange(rule.copy(actions = rule.actions + AutomationAction(AutomationActionType.NOTIFY))) },
    ) { Text(stringResource(Res.string.automation_add_action)) }
}

@Composable
private fun ConfirmRow(rule: AutomationRule, onChange: (AutomationRule) -> Unit) {
    if (!rule.changesData) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.automation_confirm),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = rule.confirm, onCheckedChange = { onChange(rule.copy(confirm = it)) })
        }
        Text(
            stringResource(
                Res.string.automation_confirm_hint,
            ) + " " + stringResource(Res.string.automation_device_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
