package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.SwitchRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TierSelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.WorkFitSelectors
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_hard_deadline
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.editor_title
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.template_dates_hint
import it.matteopinna.myroutines.feature.tasks.resources.template_description
import it.matteopinna.myroutines.feature.tasks.resources.template_name
import it.matteopinna.myroutines.feature.tasks.resources.template_new_task
import it.matteopinna.myroutines.feature.tasks.resources.template_task_checklist
import it.matteopinna.myroutines.feature.tasks.resources.template_task_due_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_task_planned_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_task_subtasks
import it.matteopinna.myroutines.feature.tasks.resources.template_task_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TaskTemplateDialog(
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, content: TaskTemplateContent) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var priorityName by rememberSaveable { mutableStateOf(Priority.NONE.name) }
    var tierName by rememberSaveable { mutableStateOf(Tier.TARGET.name) }
    var asap by rememberSaveable { mutableStateOf(false) }
    var contextName by rememberSaveable { mutableStateOf<String?>(null) }
    var energyName by rememberSaveable { mutableStateOf<String?>(null) }
    var estimate by rememberSaveable { mutableStateOf("") }
    var dueOffset by rememberSaveable { mutableStateOf("") }
    var hardDeadline by rememberSaveable { mutableStateOf(false) }
    var plannedOffset by rememberSaveable { mutableStateOf("") }
    var checklist by rememberSaveable { mutableStateOf("") }
    var subtasks by rememberSaveable { mutableStateOf("") }
    var fieldValues by rememberSaveable { mutableStateOf(emptyMap<String, String>()) }

    val parsedEstimate = estimate.toIntOrNull()
    val parsedDueOffset = dueOffset.toIntOrNull()
    val parsedPlannedOffset = plannedOffset.toIntOrNull()
    val validNumbers =
        (estimate.isBlank() || parsedEstimate != null) &&
            (dueOffset.isBlank() || parsedDueOffset != null) &&
            (plannedOffset.isBlank() || parsedPlannedOffset != null)
    val canSave = name.isNotBlank() && title.isNotBlank() && validNumbers

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.template_new_task)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.template_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(Res.string.template_description)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(Res.string.template_task_title), style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.editor_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.editor_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrioritySelector(Priority.entries.first { it.name == priorityName }) { priorityName = it.name }
                TierSelector(Tier.entries.first { it.name == tierName }) { tierName = it.name }
                SwitchRow(
                    title = stringResource(Res.string.editor_asap),
                    hint = stringResource(Res.string.editor_asap_hint),
                    checked = asap,
                    onCheckedChange = { asap = it },
                )
                WorkFitSelectors(
                    context = WorkContext.fromStorage(contextName),
                    energy = Energy.fromStorage(energyName),
                    onContext = { contextName = it?.name },
                    onEnergy = { energyName = it?.name },
                )
                TemplateCustomFields(
                    fields = fields,
                    values = fieldValues,
                    linkTargets = linkTargets,
                    today = today,
                    onValuesChange = { fieldValues = it },
                )
                OutlinedTextField(
                    value = estimate,
                    onValueChange = { estimate = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(Res.string.editor_estimate)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(Res.string.template_dates_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = dueOffset,
                    onValueChange = { dueOffset = it.filter(Char::isDigit).take(4) },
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
                        onCheckedChange = { hardDeadline = it },
                    )
                }
                OutlinedTextField(
                    value = plannedOffset,
                    onValueChange = { plannedOffset = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(Res.string.template_task_planned_offset)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = checklist,
                    onValueChange = { checklist = it },
                    label = { Text(stringResource(Res.string.template_task_checklist)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subtasks,
                    onValueChange = { subtasks = it },
                    label = { Text(stringResource(Res.string.template_task_subtasks)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        name,
                        description,
                        TaskTemplateContent(
                            title = title.trim(),
                            notes = notes,
                            priority = Priority.entries.first { it.name == priorityName },
                            fields = fieldValues,
                            asap = asap,
                            tier = Tier.entries.first { it.name == tierName },
                            estimateMinutes = parsedEstimate,
                            context = WorkContext.fromStorage(contextName),
                            energy = Energy.fromStorage(energyName),
                            dueOffsetDays = parsedDueOffset,
                            hardDeadline = hardDeadline && parsedDueOffset != null,
                            plannedOffsetDays = parsedPlannedOffset,
                            checklist = checklist.lines().filter(String::isNotBlank),
                            subtasks = subtasks.lines().filter(String::isNotBlank),
                        ),
                    )
                },
                enabled = canSave,
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
