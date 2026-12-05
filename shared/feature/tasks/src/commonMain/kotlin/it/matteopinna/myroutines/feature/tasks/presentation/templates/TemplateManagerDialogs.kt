package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.field_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.field_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.template_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.template_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.template_edit
import org.jetbrains.compose.resources.stringResource

/** The form for a new task or project template, over the [fields] of that kind. */
@Composable
internal fun NewTemplateDialog(
    kind: TemplateKind,
    fields: List<CustomField>,
    linkTargets: List<LinkChoice>,
    viewModel: TemplatesViewModel,
    onClose: () -> Unit,
) {
    if (kind == TemplateKind.TASK) {
        TaskTemplateDialog(
            fields = fields,
            linkTargets = linkTargets,
            today = viewModel.today,
            onDismiss = onClose,
            onConfirm = { name, description, content ->
                viewModel.createTaskTemplate(name, description, content) { onClose() }
            },
        )
    } else {
        ProjectTemplateDialog(
            fields = fields,
            linkTargets = linkTargets,
            today = viewModel.today,
            onDismiss = onClose,
            onConfirm = { name, description, content ->
                viewModel.createProjectTemplate(name, description, content) { onClose() }
            },
        )
    }
}

@Composable
internal fun EditFieldDialog(
    field: CustomField,
    allFields: List<CustomField>,
    onDismiss: () -> Unit,
    onSave: (CustomField) -> Unit,
    onDelete: () -> Unit,
) {
    FieldDialog(
        initial = field,
        numericNames =
            allFields
                .filter { it.scope == field.scope && it.kind.isNumeric && it.id != field.id }
                .map { it.name },
        onDismiss = onDismiss,
        onSave = onSave,
        onDelete = onDelete,
    )
}

@Composable
internal fun DeleteFieldDialog(
    field: CustomField,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Res.string.field_delete_title, field.name),
        text = stringResource(Res.string.field_delete_text),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
internal fun RenameTemplateDialog(
    template: ItemTemplate,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    TemplateNameDialog(
        title = stringResource(Res.string.template_edit),
        hint = summaryText(template.summary).ifEmpty { null },
        initialName = template.name,
        initialDescription = template.description,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
internal fun DeleteTemplateDialog(
    template: ItemTemplate,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Res.string.template_delete_title, template.name),
        text = stringResource(Res.string.template_delete_text),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}
