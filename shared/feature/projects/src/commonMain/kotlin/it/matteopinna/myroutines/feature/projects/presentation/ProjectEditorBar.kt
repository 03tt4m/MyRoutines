package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.projects.resources.duplicate_project_hint
import it.matteopinna.myroutines.feature.projects.resources.duplicate_title
import it.matteopinna.myroutines.feature.projects.resources.project_delete_text
import it.matteopinna.myroutines.feature.projects.resources.project_delete_title
import it.matteopinna.myroutines.feature.projects.resources.project_save
import it.matteopinna.myroutines.feature.projects.resources.template_save
import it.matteopinna.myroutines.feature.projects.resources.template_save_project_hint
import it.matteopinna.myroutines.feature.tasks.presentation.editor.MoreMenu
import it.matteopinna.myroutines.feature.tasks.presentation.templates.DuplicateDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProjectEditorBar(
    isNew: Boolean,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)?,
    onSave: (() -> Unit)?,
    onSaveTemplate: () -> Unit,
    onDuplicate: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Spacer(Modifier.weight(1f))
        if (onEdit != null) EditButton(onEdit)
        if (!isNew && onSave == null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (onSave != null) {
            CancelButton(onClose)
            Button(onClick = onSave) { Text(stringResource(Res.string.project_save)) }
        }
        if (!isNew && onSave == null) {
            MoreMenu(
                stringResource(Res.string.template_save),
                onSelect = onSaveTemplate,
                extraItems = listOf(stringResource(Res.string.duplicate_title) to onDuplicate),
            )
        }
    }
}

@Composable
internal fun SaveProjectTemplateDialog(
    projectName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    TemplateNameDialog(
        title = stringResource(Res.string.template_save),
        hint = stringResource(Res.string.template_save_project_hint),
        initialName = projectName,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
internal fun DeleteProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.project_delete_title)) },
        text = { Text(stringResource(Res.string.project_delete_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun DuplicateProjectDialog(open: Boolean, projectId: String, projectName: String, onDismiss: () -> Unit) {
    DuplicateDialog(
        open = open,
        initialName = projectName,
        hint = stringResource(Res.string.duplicate_project_hint),
        onDismiss = onDismiss,
        onDuplicate = { name, date -> project(projectId, name, date) },
    )
}
