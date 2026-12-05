package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.field_edit
import it.matteopinna.myroutines.feature.tasks.resources.field_formula
import it.matteopinna.myroutines.feature.tasks.resources.field_formula_hint
import it.matteopinna.myroutines.feature.tasks.resources.field_kind
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_fixed
import it.matteopinna.myroutines.feature.tasks.resources.field_name
import it.matteopinna.myroutines.feature.tasks.resources.field_new
import it.matteopinna.myroutines.feature.tasks.resources.field_options
import it.matteopinna.myroutines.feature.tasks.resources.field_target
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
internal fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
