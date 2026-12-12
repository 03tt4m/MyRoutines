package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_device_copying
import it.matteopinna.myroutines.sync.resources.copy_device_exclude
import it.matteopinna.myroutines.sync.resources.copy_device_excluded
import it.matteopinna.myroutines.sync.resources.copy_device_include
import it.matteopinna.myroutines.sync.resources.copy_device_late
import it.matteopinna.myroutines.sync.resources.copy_device_not_ready
import it.matteopinna.myroutines.sync.resources.copy_device_spare
import it.matteopinna.myroutines.sync.resources.copy_device_tasks_not_ready
import it.matteopinna.myroutines.sync.resources.copy_device_tasks_ready
import it.matteopinna.myroutines.sync.resources.copy_device_this
import it.matteopinna.myroutines.sync.resources.copy_rule_categories
import it.matteopinna.myroutines.sync.resources.copy_rule_close
import it.matteopinna.myroutines.sync.resources.copy_rule_dialog_hint
import it.matteopinna.myroutines.sync.resources.copy_rule_dialog_title
import it.matteopinna.myroutines.sync.resources.copy_rule_follow
import it.matteopinna.myroutines.sync.resources.copy_rule_global
import it.matteopinna.myroutines.sync.resources.copy_rule_none_categories
import it.matteopinna.myroutines.sync.resources.copy_rule_none_projects
import it.matteopinna.myroutines.sync.resources.copy_rule_projects
import it.matteopinna.myroutines.sync.resources.copy_rule_skip
import it.matteopinna.myroutines.sync.resources.copy_rule_yes
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CopyRulesDialog(
    state: CopyState,
    onCategoryRule: (String, Boolean?) -> Unit,
    onProjectRule: (String, Boolean?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.copy_rule_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                Text(stringResource(Res.string.copy_rule_dialog_hint))
                Text(stringResource(Res.string.copy_rule_categories), style = MaterialTheme.typography.titleSmall)
                if (state.categories.isEmpty()) {
                    Hint(stringResource(Res.string.copy_rule_none_categories))
                } else {
                    state.categories.forEach { category ->
                        CopyRuleRow(
                            title = category.name,
                            value = state.categoryRules[category.id],
                            followLabel = stringResource(Res.string.copy_rule_global),
                            onChange = { onCategoryRule(category.id, it) },
                        )
                    }
                }
                Text(stringResource(Res.string.copy_rule_projects), style = MaterialTheme.typography.titleSmall)
                if (state.projects.isEmpty()) {
                    Hint(stringResource(Res.string.copy_rule_none_projects))
                } else {
                    state.projects.forEach { project ->
                        CopyRuleRow(
                            title = listOfNotNull(project.name, project.categoryName).joinToString(" · "),
                            value = state.projectRules[project.id],
                            followLabel = stringResource(Res.string.copy_rule_follow),
                            onChange = { onProjectRule(project.id, it) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.copy_rule_close)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CopyRuleRow(
    title: String,
    value: Boolean?,
    followLabel: String,
    onChange: (Boolean?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        ) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = value == null,
                onClick = { onChange(null) },
                label = { Text(followLabel) },
            )
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = value == true,
                onClick = { onChange(true) },
                label = { Text(stringResource(Res.string.copy_rule_yes)) },
            )
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = value == false,
                onClick = { onChange(false) },
                label = { Text(stringResource(Res.string.copy_rule_skip)) },
            )
        }
    }
}

@Composable
internal fun DeviceRow(
    device: CopyDeviceRow,
    timeoutHours: Int,
    onExcluded: (Boolean) -> Unit,
    tasksOnly: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val name = if (device.isThis) stringResource(Res.string.copy_device_this, device.name) else device.name
            Text(name, style = MaterialTheme.typography.bodyLarge)
            val role = deviceRole(device, timeoutHours, tasksOnly)
            Hint("${device.platform} · $role")
            if (!tasksOnly && device.tasksReady) Hint(stringResource(Res.string.copy_device_tasks_ready))
        }
        TextButton(onClick = { onExcluded(!device.excluded) }) {
            Text(
                stringResource(if (device.excluded) Res.string.copy_device_include else Res.string.copy_device_exclude),
            )
        }
    }
}

@Composable
private fun deviceRole(device: CopyDeviceRow, timeoutHours: Int, tasksOnly: Boolean): String =
    when {
        device.excluded -> stringResource(Res.string.copy_device_excluded)
        tasksOnly && device.tasksReady -> stringResource(Res.string.copy_device_tasks_ready)
        tasksOnly -> stringResource(Res.string.copy_device_tasks_not_ready)
        device.copying -> stringResource(Res.string.copy_device_copying)
        !device.ready -> stringResource(Res.string.copy_device_not_ready)
        device.late -> stringResource(Res.string.copy_device_late, timeoutHours, dateTime(device.seenAt))
        else -> stringResource(Res.string.copy_device_spare)
    }
