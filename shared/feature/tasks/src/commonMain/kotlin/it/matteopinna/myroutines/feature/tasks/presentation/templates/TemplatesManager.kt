package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.fields_empty
import it.matteopinna.myroutines.feature.tasks.resources.templates_empty
import it.matteopinna.myroutines.feature.tasks.resources.templates_projects
import it.matteopinna.myroutines.feature.tasks.resources.templates_tasks
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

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
        FieldListSection(FieldScope.TASK, taskFields, onEdit = { editing = it }, onMove = viewModel::moveField)
        FieldListSection(FieldScope.PROJECT, projectFields, onEdit = { editing = it }, onMove = viewModel::moveField)
        if (taskTemplates.isEmpty() && projectTemplates.isEmpty()) Hint(stringResource(Res.string.templates_empty))
        TemplateListSection(
            Res.string.templates_tasks,
            taskTemplates,
            onCreate = { creating = TemplateKind.TASK },
            onRename = { renaming = it },
            onDelete = { deletingTemplate = it },
        )
        TemplateListSection(
            Res.string.templates_projects,
            projectTemplates,
            onCreate = { creating = TemplateKind.PROJECT },
            onRename = { renaming = it },
            onDelete = { deletingTemplate = it },
        )
    }

    creating?.let { kind ->
        NewTemplateDialog(
            kind = kind,
            fields = if (kind == TemplateKind.TASK) taskFields else projectFields,
            linkTargets = linkTargets,
            viewModel = viewModel,
            onClose = { creating = null },
        )
    }
    editing?.let { field ->
        EditFieldDialog(
            field = field,
            allFields = taskFields + projectFields,
            onDismiss = { editing = null },
            onSave = { viewModel.saveField(it) { editing = null } },
            onDelete = {
                editing = null
                deletingField = field
            },
        )
    }
    deletingField?.let { field ->
        DeleteFieldDialog(field, onDismiss = { deletingField = null }) {
            deletingField = null
            viewModel.deleteField(field)
        }
    }
    renaming?.let { template ->
        RenameTemplateDialog(template, onDismiss = { renaming = null }) { name, description ->
            renaming = null
            viewModel.renameTemplate(template, name, description)
        }
    }
    deletingTemplate?.let { template ->
        DeleteTemplateDialog(template, onDismiss = { deletingTemplate = null }) {
            deletingTemplate = null
            viewModel.deleteTemplate(template)
        }
    }
}
