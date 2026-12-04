package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.field_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.field_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.field_edit
import it.matteopinna.myroutines.feature.tasks.resources.field_error_duplicate
import it.matteopinna.myroutines.feature.tasks.resources.field_error_formula
import it.matteopinna.myroutines.feature.tasks.resources.field_error_name
import it.matteopinna.myroutines.feature.tasks.resources.field_error_options
import it.matteopinna.myroutines.feature.tasks.resources.field_formula
import it.matteopinna.myroutines.feature.tasks.resources.field_formula_hint
import it.matteopinna.myroutines.feature.tasks.resources.field_kind
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_boolean
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_calculated
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_date
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_datetime
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_duration
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_fixed
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_link
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_number
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_percentage
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_rating
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_select
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_text
import it.matteopinna.myroutines.feature.tasks.resources.field_move_down
import it.matteopinna.myroutines.feature.tasks.resources.field_move_up
import it.matteopinna.myroutines.feature.tasks.resources.field_name
import it.matteopinna.myroutines.feature.tasks.resources.field_new
import it.matteopinna.myroutines.feature.tasks.resources.field_options
import it.matteopinna.myroutines.feature.tasks.resources.field_target
import it.matteopinna.myroutines.feature.tasks.resources.fields_add
import it.matteopinna.myroutines.feature.tasks.resources.fields_empty
import it.matteopinna.myroutines.feature.tasks.resources.fields_projects
import it.matteopinna.myroutines.feature.tasks.resources.fields_tasks
import it.matteopinna.myroutines.feature.tasks.resources.link_target_goal
import it.matteopinna.myroutines.feature.tasks.resources.link_target_project
import it.matteopinna.myroutines.feature.tasks.resources.link_target_routine
import it.matteopinna.myroutines.feature.tasks.resources.link_target_task
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.template_create_from_scratch
import it.matteopinna.myroutines.feature.tasks.resources.template_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.template_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.template_edit
import it.matteopinna.myroutines.feature.tasks.resources.template_error_name
import it.matteopinna.myroutines.feature.tasks.resources.template_error_title
import it.matteopinna.myroutines.feature.tasks.resources.template_new_task
import it.matteopinna.myroutines.feature.tasks.resources.templates_empty
import it.matteopinna.myroutines.feature.tasks.resources.templates_projects
import it.matteopinna.myroutines.feature.tasks.resources.templates_tasks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

class TemplatesViewModel(
    private val fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val taskFields: StateFlow<List<CustomField>> = fields.observeFields(FieldScope.TASK).shared()
    val projectFields: StateFlow<List<CustomField>> = fields.observeFields(FieldScope.PROJECT).shared()
    val taskTemplates: StateFlow<List<ItemTemplate>> = templates.observe(TemplateKind.TASK).shared()
    val projectTemplates: StateFlow<List<ItemTemplate>> = templates.observe(TemplateKind.PROJECT).shared()
    val linkTargets: StateFlow<List<LinkChoice>> = fields.observeLinkTargets().shared()
    val today: LocalDate = clock.today(zones.current())

    /** Closes the dialog through [onSaved] only when the field is valid; otherwise says what is wrong. */
    fun saveField(field: CustomField, onSaved: () -> Unit) {
        viewModelScope.launch {
            when (val outcome = fields.saveField(field)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val error = outcome.error as? AppError.Validation
                    if (error ==
                        null
                    ) {
                        queue.reportFailure(outcome)
                    } else {
                        queue.send(UserMessage(fieldError(error.field)))
                    }
                }
            }
        }
    }

    fun moveField(field: CustomField, offset: Int) = perform { fields.moveField(field.id, offset) }

    fun deleteField(field: CustomField) = perform { fields.deleteField(field.id) }

    fun renameTemplate(template: ItemTemplate, name: String, description: String) =
        perform { templates.rename(template.id, name, description) }

    fun createTaskTemplate(
        name: String,
        description: String,
        content: TaskTemplateContent,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = templates.createTaskFromScratch(name, description, content)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val validation = outcome.error as? AppError.Validation
                    if (validation?.field == "title") {
                        queue.send(UserMessage(Res.string.template_error_title))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    fun createProjectTemplate(
        name: String,
        description: String,
        content: ProjectTemplateContent,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = templates.createProjectFromScratch(name, description, content)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val validation = outcome.error as? AppError.Validation
                    if (validation?.field == "name") {
                        queue.send(UserMessage(Res.string.template_error_name))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    fun deleteTemplate(template: ItemTemplate) = perform { templates.delete(template.id) }

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }

    private fun <T> Flow<List<T>>.shared(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
}

private fun fieldError(field: String): StringResource =
    when (field) {
        CustomField.FIELD_DUPLICATE -> Res.string.field_error_duplicate
        CustomField.FIELD_OPTIONS -> Res.string.field_error_options
        CustomField.FIELD_FORMULA -> Res.string.field_error_formula
        else -> Res.string.field_error_name
    }

internal fun FieldKind.label(): StringResource =
    when (this) {
        FieldKind.TEXT -> Res.string.field_kind_text
        FieldKind.NUMBER -> Res.string.field_kind_number
        FieldKind.BOOLEAN -> Res.string.field_kind_boolean
        FieldKind.DATE -> Res.string.field_kind_date
        FieldKind.DATETIME -> Res.string.field_kind_datetime
        FieldKind.SELECT -> Res.string.field_kind_select
        FieldKind.RATING -> Res.string.field_kind_rating
        FieldKind.DURATION -> Res.string.field_kind_duration
        FieldKind.PERCENTAGE -> Res.string.field_kind_percentage
        FieldKind.CALCULATED -> Res.string.field_kind_calculated
        FieldKind.LINK -> Res.string.field_kind_link
    }

private fun LinkTarget.label(): StringResource =
    when (this) {
        LinkTarget.TASK -> Res.string.link_target_task
        LinkTarget.PROJECT -> Res.string.link_target_project
        LinkTarget.GOAL -> Res.string.link_target_goal
        LinkTarget.ROUTINE -> Res.string.link_target_routine
    }

/** Custom fields and templates, for the settings page (spec §3 Templates/custom fields). */
@Composable
fun TemplatesManager(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<TemplatesViewModel>()
    val taskFields by viewModel.taskFields.collectAsStateWithLifecycle()
    val projectFields by viewModel.projectFields.collectAsStateWithLifecycle()
    val linkTargets by viewModel.linkTargets.collectAsStateWithLifecycle()
    val taskTemplates by viewModel.taskTemplates.collectAsStateWithLifecycle()
    val projectTemplates by viewModel.projectTemplates.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editing by remember { mutableStateOf<CustomField?>(null) }
    var deletingField by remember { mutableStateOf<CustomField?>(null) }
    var renaming by remember { mutableStateOf<ItemTemplate?>(null) }
    var deletingTemplate by remember { mutableStateOf<ItemTemplate?>(null) }
    var creating by remember { mutableStateOf<TemplateKind?>(null) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (taskFields.isEmpty() && projectFields.isEmpty()) Hint(stringResource(Res.string.fields_empty))
        listOf(FieldScope.TASK to taskFields, FieldScope.PROJECT to projectFields).forEach { (scope, list) ->
            SectionHeader(
                stringResource(
                    if (scope ==
                        FieldScope.TASK
                    ) {
                        Res.string.fields_tasks
                    } else {
                        Res.string.fields_projects
                    },
                ),
            )
            list.forEachIndexed { index, field ->
                FieldRow(
                    field = field,
                    canMoveUp = index > 0,
                    canMoveDown = index < list.lastIndex,
                    onEdit = { editing = field },
                    onMove = { viewModel.moveField(field, it) },
                )
            }
            TextButton(onClick = { editing = CustomField("", scope, "", FieldKind.TEXT) }) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
                )
                Text(stringResource(Res.string.fields_add))
            }
        }
        if (taskTemplates.isEmpty() && projectTemplates.isEmpty()) Hint(stringResource(Res.string.templates_empty))
        SectionHeader(stringResource(Res.string.templates_tasks))
        NewTemplateButton { creating = TemplateKind.TASK }
        taskTemplates.forEach { template ->
            TemplateRow(template, { renaming = template }, { deletingTemplate = template })
        }
        SectionHeader(stringResource(Res.string.templates_projects))
        NewTemplateButton { creating = TemplateKind.PROJECT }
        projectTemplates.forEach { template ->
            TemplateRow(template, { renaming = template }, { deletingTemplate = template })
        }
    }

    creating?.let { kind ->
        if (kind == TemplateKind.TASK) {
            TaskTemplateDialog(
                fields = taskFields,
                linkTargets = linkTargets,
                today = viewModel.today,
                onDismiss = { creating = null },
                onConfirm = { name, description, content ->
                    viewModel.createTaskTemplate(name, description, content) { creating = null }
                },
            )
        } else {
            ProjectTemplateDialog(
                fields = projectFields,
                linkTargets = linkTargets,
                today = viewModel.today,
                onDismiss = { creating = null },
                onConfirm = { name, description, content ->
                    viewModel.createProjectTemplate(name, description, content) { creating = null }
                },
            )
        }
    }

    editing?.let { field ->
        FieldDialog(
            initial = field,
            numericNames =
                (taskFields + projectFields)
                    .filter {
                        it.scope == field.scope && it.kind.isNumeric &&
                            it.id != field.id
                    }.map { it.name },
            onDismiss = { editing = null },
            onSave = { viewModel.saveField(it) { editing = null } },
            onDelete = {
                editing = null
                deletingField = field
            },
        )
    }
    deletingField?.let { field ->
        ConfirmDialog(
            title = stringResource(Res.string.field_delete_title, field.name),
            text = stringResource(Res.string.field_delete_text),
            onDismiss = { deletingField = null },
            onConfirm = {
                deletingField = null
                viewModel.deleteField(field)
            },
        )
    }
    renaming?.let { template ->
        TemplateNameDialog(
            title = stringResource(Res.string.template_edit),
            hint = summaryText(template.summary).ifEmpty { null },
            initialName = template.name,
            initialDescription = template.description,
            onDismiss = { renaming = null },
            onConfirm = { name, description ->
                renaming = null
                viewModel.renameTemplate(template, name, description)
            },
        )
    }
    deletingTemplate?.let { template ->
        ConfirmDialog(
            title = stringResource(Res.string.template_delete_title, template.name),
            text = stringResource(Res.string.template_delete_text),
            onDismiss = { deletingTemplate = null },
            onConfirm = {
                deletingTemplate = null
                viewModel.deleteTemplate(template)
            },
        )
    }
}

@Composable
private fun NewTemplateButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
        )
        Text(stringResource(Res.string.template_create_from_scratch))
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun FieldRow(
    field: CustomField,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(field.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(field.kind.label()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.field_move_up))
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.field_move_down))
        }
    }
}

@Composable
private fun TemplateRow(template: ItemTemplate, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(template.name, style = MaterialTheme.typography.bodyLarge)
            val detail = listOf(template.description, summaryText(template.summary)).filter { it.isNotBlank() }
            if (detail.isNotEmpty()) {
                Text(
                    detail.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
        }
    }
}

/** Name, type and the settings of that type; the type is chosen once, when the field is new. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldDialog(
    initial: CustomField,
    numericNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (CustomField) -> Unit,
    onDelete: () -> Unit,
) {
    var field by remember(initial.id) { mutableStateOf(initial) }
    var options by remember(initial.id) { mutableStateOf(initial.options.joinToString("\n")) }
    val isNew = initial.id.isBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) Res.string.field_new else Res.string.field_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                OutlinedTextField(
                    value = field.name,
                    onValueChange = { field = field.copy(name = it) },
                    label = { Text(stringResource(Res.string.field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(Res.string.field_kind), style = MaterialTheme.typography.bodyLarge)
                if (isNew) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FieldKind.entries.forEach { kind ->
                            FilterChip(
                                selected = field.kind == kind,
                                onClick = { field = field.copy(kind = kind) },
                                label = { Text(stringResource(kind.label())) },
                            )
                        }
                    }
                } else {
                    Text(
                        stringResource(field.kind.label()) + ". " + stringResource(Res.string.field_kind_fixed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (field.kind) {
                    FieldKind.SELECT -> {
                        OutlinedTextField(
                            value = options,
                            onValueChange = {
                                options = it
                                field = field.copy(options = it.lines())
                            },
                            label = { Text(stringResource(Res.string.field_options)) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    FieldKind.CALCULATED -> {
                        OutlinedTextField(
                            value = field.formula,
                            onValueChange = { field = field.copy(formula = it) },
                            label = { Text(stringResource(Res.string.field_formula)) },
                            supportingText = { Text(stringResource(Res.string.field_formula_hint)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (numericNames.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                                numericNames.forEach { name ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            field =
                                                field.copy(formula = (field.formula.trimEnd() + " {$name}").trim())
                                        },
                                        label = { Text(name) },
                                    )
                                }
                            }
                        }
                    }

                    FieldKind.LINK -> {
                        Text(stringResource(Res.string.field_target), style = MaterialTheme.typography.bodyLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                            LinkTarget.entries.forEach { target ->
                                FilterChip(
                                    selected = field.target == target,
                                    onClick = { field = field.copy(target = target) },
                                    label = { Text(stringResource(target.label())) },
                                )
                            }
                        }
                    }

                    else -> {}
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(field) }, enabled = field.name.isNotBlank()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            Row {
                if (!isNew) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
}

@Composable
private fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
