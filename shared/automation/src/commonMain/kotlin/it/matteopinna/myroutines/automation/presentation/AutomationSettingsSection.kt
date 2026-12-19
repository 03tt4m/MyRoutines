package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_delete
import it.matteopinna.myroutines.automation.resources.automation_edit
import it.matteopinna.myroutines.automation.resources.automation_empty
import it.matteopinna.myroutines.automation.resources.automation_group
import it.matteopinna.myroutines.automation.resources.automation_ignore
import it.matteopinna.myroutines.automation.resources.automation_new
import it.matteopinna.myroutines.automation.resources.automation_pending
import it.matteopinna.myroutines.automation.resources.automation_recent
import it.matteopinna.myroutines.automation.resources.automation_rule_newer
import it.matteopinna.myroutines.automation.resources.automation_run
import it.matteopinna.myroutines.automation.resources.automation_title
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val RECENT_SHOWN = 5

/** The rules, what waits for an answer and the latest runs (spec §13, ADR 0023). */
@Composable
internal fun AutomationSettingsSection() {
    val viewModel = koinViewModel<AutomationViewModel>()
    ShowMessages(viewModel.messages)
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<AutomationRule?>(null) }

    editing?.let { rule ->
        RuleEditorPage(rule, viewModel, onDismiss = { editing = null })
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SettingsHeading(stringResource(Res.string.automation_title))
        Text(
            stringResource(Res.string.automation_group),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (pending.isNotEmpty()) {
            Text(stringResource(Res.string.automation_pending), style = MaterialTheme.typography.labelLarge)
            pending.forEach { item ->
                RunRow(item) {
                    TextButton(
                        onClick = { viewModel.confirm(item.run) },
                    ) { Text(stringResource(Res.string.automation_run)) }
                    TextButton(
                        onClick = { viewModel.ignore(item.run) },
                    ) { Text(stringResource(Res.string.automation_ignore)) }
                }
            }
        }
        if (rules.isEmpty()) {
            Text(stringResource(Res.string.automation_empty), style = MaterialTheme.typography.bodyMedium)
        }
        rules.forEach { rule ->
            RuleRow(rule, viewModel, onEdit = { editing = rule })
        }
        OutlinedButton(onClick = { editing = AutomationRule(id = "", name = "") }) {
            Text(stringResource(Res.string.automation_new))
        }
        if (recent.isNotEmpty()) {
            Text(stringResource(Res.string.automation_recent), style = MaterialTheme.typography.labelLarge)
            recent.take(RECENT_SHOWN).forEach { RunRow(it) }
        }
    }
}

@Composable
private fun RuleRow(rule: AutomationRule, viewModel: AutomationViewModel, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(rule.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (rule.unreadable) stringResource(Res.string.automation_rule_newer) else rule.summary(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Its editor would show only part of it (E-A7-1).
        if (!rule.unreadable) TextButton(onClick = onEdit) { Text(stringResource(Res.string.automation_edit)) }
        TextButton(onClick = { viewModel.delete(rule) }) { Text(stringResource(Res.string.automation_delete)) }
        Switch(checked = rule.enabled, onCheckedChange = { viewModel.setEnabled(rule, it) })
    }
}

@Composable
private fun RunRow(item: RunItem, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.ruleName, style = MaterialTheme.typography.bodyMedium)
            val detail = listOf(stringResource(item.run.status.label()), item.run.detail).filter { it.isNotBlank() }
            Text(
                detail.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        actions()
    }
}
