package it.matteopinna.myroutines.feature.tasks.presentation.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.own_field_add
import it.matteopinna.myroutines.feature.tasks.resources.own_field_boolean
import it.matteopinna.myroutines.feature.tasks.resources.own_field_date
import it.matteopinna.myroutines.feature.tasks.resources.own_field_name
import it.matteopinna.myroutines.feature.tasks.resources.own_field_number
import it.matteopinna.myroutines.feature.tasks.resources.own_field_remove
import it.matteopinna.myroutines.feature.tasks.resources.own_field_text
import it.matteopinna.myroutines.feature.tasks.resources.save
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The custom fields at the bottom of a task or project form, with adding and removing its own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnFields(values: CustomValues, state: FieldsState, today: LocalDate) {
    CustomFieldsCard(state, today, values::set)
    if (!values.canAdd) return
    var adding by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        state.fields.filter { it.entityId != null }.forEach { field ->
            InputChip(
                selected = false,
                onClick = { values.removeField(field.id) },
                label = { Text(stringResource(Res.string.own_field_remove, field.name)) },
            )
        }
        TextButton(onClick = { adding = true }) { Text(stringResource(Res.string.own_field_add)) }
    }
    if (adding) {
        NewFieldDialog(onDismiss = { adding = false }) { name, kind ->
            adding = false
            values.addField(name, kind)
        }
    }
}

/** Only the kinds that need no further settings. */
private val SIMPLE_KINDS: List<Pair<FieldKind, StringResource>> =
    listOf(
        FieldKind.TEXT to Res.string.own_field_text,
        FieldKind.NUMBER to Res.string.own_field_number,
        FieldKind.BOOLEAN to Res.string.own_field_boolean,
        FieldKind.DATE to Res.string.own_field_date,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewFieldDialog(onDismiss: () -> Unit, onSave: (String, FieldKind) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(FieldKind.TEXT) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.own_field_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.own_field_name)) },
                    singleLine = true,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    SIMPLE_KINDS.forEach { (option, label) ->
                        FilterChip(kind == option, { kind = option }, { Text(stringResource(label)) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, kind) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
