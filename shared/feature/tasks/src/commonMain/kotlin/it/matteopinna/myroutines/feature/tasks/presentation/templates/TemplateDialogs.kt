package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.TemplateSummary
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.template_count_checklist
import it.matteopinna.myroutines.feature.tasks.resources.template_count_fields
import it.matteopinna.myroutines.feature.tasks.resources.template_count_links
import it.matteopinna.myroutines.feature.tasks.resources.template_count_milestones
import it.matteopinna.myroutines.feature.tasks.resources.template_count_reminders
import it.matteopinna.myroutines.feature.tasks.resources.template_count_subtasks
import it.matteopinna.myroutines.feature.tasks.resources.template_count_tasks
import it.matteopinna.myroutines.feature.tasks.resources.template_create
import it.matteopinna.myroutines.feature.tasks.resources.template_description
import it.matteopinna.myroutines.feature.tasks.resources.template_name
import it.matteopinna.myroutines.feature.tasks.resources.template_pick
import it.matteopinna.myroutines.feature.tasks.resources.template_project_name
import it.matteopinna.myroutines.feature.tasks.resources.template_repeat_end
import it.matteopinna.myroutines.feature.tasks.resources.template_repeats
import it.matteopinna.myroutines.feature.tasks.resources.template_start
import it.matteopinna.myroutines.feature.tasks.resources.template_use_project
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Name and description of a template, with what it will copy; also used to edit them later. */
@Composable
fun TemplateNameDialog(
    title: String,
    hint: String?,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit,
    initialDescription: String = "",
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, description) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Picks a project template, the new project's name and its start day. */
@Composable
fun ProjectFromTemplateDialog(
    templates: List<ItemTemplate>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onCreate: (template: ItemTemplate, name: String, start: LocalDate, repeatUntil: LocalDate?) -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(templates.firstOrNull()?.id) }
    var name by rememberSaveable { mutableStateOf(templates.firstOrNull()?.name.orEmpty()) }
    var start by rememberSaveable { mutableStateOf(today.toString()) }
    var chosenEnd by rememberSaveable { mutableStateOf<String?>(null) }
    val template = templates.firstOrNull { it.id == chosen }
    val end = chosenEnd?.let(LocalDate::parse) ?: defaultRepeatEnd(LocalDate.parse(start))
    val repeats = template?.summary?.repeats == true
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.template_use_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                LinkPicker(
                    label = stringResource(Res.string.template_pick),
                    items = templates,
                    selected = template,
                    noneLabel = "",
                    name = { it.name },
                    color = null,
                    onSelected = { picked ->
                        if (picked != null) {
                            if (name.isBlank() || name == template?.name) name = picked.name
                            chosen = picked.id
                        }
                    },
                )
                template?.let {
                    val summary = summaryText(it.summary)
                    if (summary.isNotEmpty()) {
                        Text(
                            summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.template_project_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateRow(stringResource(Res.string.template_start), LocalDate.parse(start), today) { date ->
                    start = (date ?: today).toString()
                }
                if (repeats) {
                    DateRow(stringResource(Res.string.template_repeat_end), end, today) { date ->
                        chosenEnd = date?.toString()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { template?.let { onCreate(it, name, LocalDate.parse(start), end.takeIf { repeats }) } },
                enabled = template != null && name.isNotBlank(),
            ) { Text(stringResource(Res.string.template_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** "3 tappe · 5 attività · si ripete": what a template holds; empty when it holds only plain fields. */
@Composable
internal fun summaryText(summary: TemplateSummary): String {
    val parts = mutableListOf<String>()
    if (summary.milestones > 0) {
        parts += pluralStringResource(Res.plurals.template_count_milestones, summary.milestones, summary.milestones)
    }
    if (summary.tasks > 0) parts += pluralStringResource(Res.plurals.template_count_tasks, summary.tasks, summary.tasks)
    if (summary.subtasks > 0) {
        parts += pluralStringResource(Res.plurals.template_count_subtasks, summary.subtasks, summary.subtasks)
    }
    if (summary.checklist > 0) {
        parts += pluralStringResource(Res.plurals.template_count_checklist, summary.checklist, summary.checklist)
    }
    if (summary.links > 0) parts += pluralStringResource(Res.plurals.template_count_links, summary.links, summary.links)
    if (summary.fields >
        0
    ) {
        parts += pluralStringResource(Res.plurals.template_count_fields, summary.fields, summary.fields)
    }
    if (summary.reminders > 0) {
        parts += pluralStringResource(Res.plurals.template_count_reminders, summary.reminders, summary.reminders)
    }
    if (summary.repeats) parts += stringResource(Res.string.template_repeats)
    return parts.joinToString(" · ")
}
