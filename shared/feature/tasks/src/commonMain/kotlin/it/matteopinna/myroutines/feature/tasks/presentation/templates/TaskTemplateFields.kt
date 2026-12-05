package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.feature.tasks.presentation.editor.SwitchRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_hard_deadline
import it.matteopinna.myroutines.feature.tasks.resources.template_dates_hint
import it.matteopinna.myroutines.feature.tasks.resources.template_task_checklist
import it.matteopinna.myroutines.feature.tasks.resources.template_task_due_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_task_planned_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_task_subtasks
import org.jetbrains.compose.resources.stringResource

/** Deadline and planned day of a task template, counted in days from when it is used. */
@Composable
internal fun TemplateDateFields(
    dueOffset: String,
    onDueOffset: (String) -> Unit,
    hardDeadline: Boolean,
    onHardDeadline: (Boolean) -> Unit,
    plannedOffset: String,
    onPlannedOffset: (String) -> Unit,
) {
    Text(stringResource(Res.string.template_dates_hint), style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(
        value = dueOffset,
        onValueChange = { onDueOffset(it.filter(Char::isDigit).take(4)) },
        label = { Text(stringResource(Res.string.template_task_due_offset)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (dueOffset.isNotBlank()) {
        SwitchRow(
            title = stringResource(Res.string.editor_hard_deadline),
            hint = null,
            checked = hardDeadline,
            onCheckedChange = onHardDeadline,
        )
    }
    OutlinedTextField(
        value = plannedOffset,
        onValueChange = { onPlannedOffset(it.filter(Char::isDigit).take(4)) },
        label = { Text(stringResource(Res.string.template_task_planned_offset)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Checklist and subtasks of a task template, one per line. */
@Composable
internal fun TemplateListFields(
    checklist: String,
    onChecklist: (String) -> Unit,
    subtasks: String,
    onSubtasks: (String) -> Unit,
) {
    OutlinedTextField(
        value = checklist,
        onValueChange = onChecklist,
        label = { Text(stringResource(Res.string.template_task_checklist)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = subtasks,
        onValueChange = onSubtasks,
        label = { Text(stringResource(Res.string.template_task_subtasks)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
}
