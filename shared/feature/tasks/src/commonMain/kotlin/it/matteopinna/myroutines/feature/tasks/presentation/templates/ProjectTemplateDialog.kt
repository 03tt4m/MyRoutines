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
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.fields.FieldsState
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.project_objective
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.template_description
import it.matteopinna.myroutines.feature.tasks.resources.template_name
import it.matteopinna.myroutines.feature.tasks.resources.template_new_project
import it.matteopinna.myroutines.feature.tasks.resources.template_project_due_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_project_dates_hint
import it.matteopinna.myroutines.feature.tasks.resources.template_project_milestones
import it.matteopinna.myroutines.feature.tasks.resources.template_project_tasks
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProjectTemplateDialog(
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, content: ProjectTemplateContent) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var objective by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var priorityName by rememberSaveable { mutableStateOf(Priority.NONE.name) }
    var dueOffset by rememberSaveable { mutableStateOf("") }
    var milestones by rememberSaveable { mutableStateOf("") }
    var tasks by rememberSaveable { mutableStateOf("") }
    var fieldValues by rememberSaveable { mutableStateOf(emptyMap<String, String>()) }

    val parsedDueOffset = dueOffset.toIntOrNull()
    val canSave = name.isNotBlank() && (dueOffset.isBlank() || parsedDueOffset != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.template_new_project)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text(stringResource(Res.string.project_objective)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.editor_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                CustomFieldsCard(
                    state = FieldsState(fields, fieldValues, FieldValues.calculated(fields, fieldValues), linkTargets),
                    today = today,
                ) { field, input, _ ->
                    val normalized = FieldValues.normalize(field, input)
                    if (normalized == null) {
                        false
                    } else {
                        fieldValues =
                            if (normalized.isEmpty()) {
                                fieldValues - field.id
                            } else {
                                fieldValues + (field.id to normalized)
                            }
                        true
                    }
                }
                PrioritySelector(Priority.entries.first { it.name == priorityName }) { priorityName = it.name }
                Text(stringResource(Res.string.template_project_dates_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = dueOffset,
                    onValueChange = { dueOffset = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(Res.string.template_project_due_offset)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = milestones,
                    onValueChange = { milestones = it },
                    label = { Text(stringResource(Res.string.template_project_milestones)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tasks,
                    onValueChange = { tasks = it },
                    label = { Text(stringResource(Res.string.template_project_tasks)) },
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
                        ProjectTemplateContent(
                            objective = objective,
                            notes = notes,
                            priority = Priority.entries.first { it.name == priorityName },
                            fields = fieldValues,
                            dueOffsetDays = parsedDueOffset,
                            milestones = milestones.lines(),
                            taskTitles = tasks.lines(),
                        ),
                    )
                },
                enabled = canSave,
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
