package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.project_objective
import it.matteopinna.myroutines.feature.tasks.resources.template_description
import it.matteopinna.myroutines.feature.tasks.resources.template_name
import it.matteopinna.myroutines.feature.tasks.resources.template_project_dates_hint
import it.matteopinna.myroutines.feature.tasks.resources.template_project_due_offset
import it.matteopinna.myroutines.feature.tasks.resources.template_project_milestones
import it.matteopinna.myroutines.feature.tasks.resources.template_project_tasks
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val LIST_LINES = 3

/** What the new project template dialog is being filled with. */
internal class ProjectTemplateForm(
    name: MutableState<String>,
    description: MutableState<String>,
    objective: MutableState<String>,
    notes: MutableState<String>,
    priorityName: MutableState<String>,
    dueOffset: MutableState<String>,
    milestones: MutableState<String>,
    tasks: MutableState<String>,
    fieldValues: MutableState<Map<String, String>>,
) {
    var name by name
    var description by description
    var objective by objective
    var notes by notes
    var priorityName by priorityName
    var dueOffset by dueOffset
    var milestones by milestones
    var tasks by tasks
    var fieldValues by fieldValues

    val priority: Priority get() = Priority.entries.first { it.name == priorityName }

    val canSave: Boolean
        get() = name.isNotBlank() && (dueOffset.isBlank() || dueOffset.toIntOrNull() != null)

    fun content(): ProjectTemplateContent =
        ProjectTemplateContent(
            objective = objective,
            notes = notes,
            priority = priority,
            fields = fieldValues,
            dueOffsetDays = dueOffset.toIntOrNull(),
            milestones = milestones.lines(),
            taskTitles = tasks.lines(),
        )
}

@Composable
internal fun rememberProjectTemplateForm(): ProjectTemplateForm {
    val name = rememberSaveable { mutableStateOf("") }
    val description = rememberSaveable { mutableStateOf("") }
    val objective = rememberSaveable { mutableStateOf("") }
    val notes = rememberSaveable { mutableStateOf("") }
    val priorityName = rememberSaveable { mutableStateOf(Priority.NONE.name) }
    val dueOffset = rememberSaveable { mutableStateOf("") }
    val milestones = rememberSaveable { mutableStateOf("") }
    val tasks = rememberSaveable { mutableStateOf("") }
    val fieldValues = rememberSaveable { mutableStateOf(emptyMap<String, String>()) }
    return remember {
        ProjectTemplateForm(
            name,
            description,
            objective,
            notes,
            priorityName,
            dueOffset,
            milestones,
            tasks,
            fieldValues,
        )
    }
}

/** The fields of the dialog, as siblings of its scrolling column. */
@Composable
internal fun ProjectTemplateFields(
    form: ProjectTemplateForm,
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
) {
    TemplateTextField(Res.string.template_name, form.name, singleLine = true) { form.name = it }
    TemplateTextField(Res.string.template_description, form.description) { form.description = it }
    TemplateTextField(Res.string.project_objective, form.objective) { form.objective = it }
    TemplateTextField(Res.string.editor_notes, form.notes, minLines = 2) { form.notes = it }
    TemplateCustomFields(
        fields = fields,
        values = form.fieldValues,
        linkTargets = linkTargets,
        today = today,
        onValuesChange = { form.fieldValues = it },
    )
    PrioritySelector(form.priority) { form.priorityName = it.name }
    Text(stringResource(Res.string.template_project_dates_hint), style = MaterialTheme.typography.bodySmall)
    TemplateNumberField(Res.string.template_project_due_offset, form.dueOffset) { form.dueOffset = it }
    TemplateTextField(Res.string.template_project_milestones, form.milestones, minLines = LIST_LINES) {
        form.milestones = it
    }
    TemplateTextField(Res.string.template_project_tasks, form.tasks, minLines = LIST_LINES) { form.tasks = it }
}
