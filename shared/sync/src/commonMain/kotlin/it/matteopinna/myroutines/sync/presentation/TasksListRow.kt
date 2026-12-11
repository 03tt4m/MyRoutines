package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.semantics.Role
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.tasks_bind_category
import it.matteopinna.myroutines.sync.resources.tasks_bind_none
import it.matteopinna.myroutines.sync.resources.tasks_bind_project
import it.matteopinna.myroutines.sync.resources.tasks_confirm
import it.matteopinna.myroutines.sync.resources.tasks_default_list
import it.matteopinna.myroutines.sync.tasks.BindingTargets
import it.matteopinna.myroutines.sync.tasks.TaskListChoiceRow
import org.jetbrains.compose.resources.stringResource

/** One Google list: used or not, bound to a project or a category, default for new tasks. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TasksListRow(list: TaskListChoiceRow, targets: BindingTargets, onChange: (TaskListChoiceRow) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        SwitchLine(list.title, list.enabled) { onChange(list.copy(enabled = it)) }
        if (list.enabled) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                BindingMenu(list, targets, onChange)
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = list.isDefault,
                    onClick = { onChange(list.copy(isDefault = !list.isDefault)) },
                    label = { Text(stringResource(Res.string.tasks_default_list)) },
                )
            }
        }
    }
}

@Composable
internal fun TasksImportChoice(confirm: Boolean, onChange: (Boolean) -> Unit) {
    SwitchLine(stringResource(Res.string.tasks_confirm), confirm, onChange)
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun BindingMenu(list: TaskListChoiceRow, targets: BindingTargets, onChange: (TaskListChoiceRow) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val project = targets.projects.firstOrNull { it.id == list.projectId }
    val category = targets.categories.firstOrNull { it.id == list.categoryId }
    val label =
        when {
            project != null -> stringResource(Res.string.tasks_bind_project, project.name)
            category != null -> stringResource(Res.string.tasks_bind_category, category.name)
            else -> stringResource(Res.string.tasks_bind_none)
        }
    val choose = { projectId: String?, categoryId: String? ->
        open = false
        onChange(list.copy(projectId = projectId, categoryId = categoryId))
    }
    OutlinedButton(onClick = { open = true }) { Text(label) }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text(stringResource(Res.string.tasks_bind_none)) }, onClick = { choose(null, null) })
        targets.projects.forEach {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.tasks_bind_project, it.name)) },
                onClick = { choose(it.id, null) },
            )
        }
        targets.categories.forEach {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.tasks_bind_category, it.name)) },
                onClick = { choose(null, it.id) },
            )
        }
    }
}
