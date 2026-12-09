package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.field_edit
import it.matteopinna.myroutines.feature.tasks.resources.field_name
import it.matteopinna.myroutines.feature.tasks.resources.field_new
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource

/** Name, type and the settings of that type; the type is chosen once, when the field is new. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FieldDialog(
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
                FieldKindPicker(field.kind, isNew) { field = field.copy(kind = it) }
                when (field.kind) {
                    FieldKind.SELECT -> {
                        SelectOptionsField(options) {
                            options = it
                            field = field.copy(options = it.lines())
                        }
                    }

                    FieldKind.CALCULATED -> {
                        FormulaFields(field, numericNames) { field = it }
                    }

                    FieldKind.LINK -> {
                        LinkTargetPicker(field.target) { field = field.copy(target = it) }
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
internal fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
