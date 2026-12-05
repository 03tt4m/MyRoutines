package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.SwitchRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TierSelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.WorkFitSelectors
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.editor_title
import it.matteopinna.myroutines.feature.tasks.resources.template_description
import it.matteopinna.myroutines.feature.tasks.resources.template_name
import it.matteopinna.myroutines.feature.tasks.resources.template_task_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The fields of the new task template dialog, as siblings of its scrolling column. */
@Composable
internal fun TaskTemplateBody(
    form: TaskTemplateForm,
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
) {
    TaskTemplateIdentity(form)
    TaskTemplatePlanning(form)
    TemplateCustomFields(
        fields = fields,
        values = form.fieldValues,
        linkTargets = linkTargets,
        today = today,
        onValuesChange = { form.fieldValues = it },
    )
    TemplateNumberField(Res.string.editor_estimate, form.estimate) { form.estimate = it }
    TemplateDateFields(
        dueOffset = form.dueOffset,
        onDueOffset = { form.dueOffset = it },
        hardDeadline = form.hardDeadline,
        onHardDeadline = { form.hardDeadline = it },
        plannedOffset = form.plannedOffset,
        onPlannedOffset = { form.plannedOffset = it },
    )
    TemplateListFields(form.checklist, { form.checklist = it }, form.subtasks, { form.subtasks = it })
}

@Composable
private fun TaskTemplateIdentity(form: TaskTemplateForm) {
    TemplateTextField(Res.string.template_name, form.name, singleLine = true) { form.name = it }
    TemplateTextField(Res.string.template_description, form.description) { form.description = it }
    Text(stringResource(Res.string.template_task_title), style = MaterialTheme.typography.titleSmall)
    TemplateTextField(Res.string.editor_title, form.title, singleLine = true) { form.title = it }
    TemplateTextField(Res.string.editor_notes, form.notes, minLines = 2) { form.notes = it }
}

@Composable
private fun TaskTemplatePlanning(form: TaskTemplateForm) {
    PrioritySelector(form.priority) { form.priorityName = it.name }
    TierSelector(form.tier) { form.tierName = it.name }
    SwitchRow(
        title = stringResource(Res.string.editor_asap),
        hint = stringResource(Res.string.editor_asap_hint),
        checked = form.asap,
        onCheckedChange = { form.asap = it },
    )
    WorkFitSelectors(
        context = WorkContext.fromStorage(form.contextName),
        energy = Energy.fromStorage(form.energyName),
        onContext = { form.contextName = it?.name },
        onEnergy = { form.energyName = it?.name },
    )
}
