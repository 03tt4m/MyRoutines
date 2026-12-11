package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_all
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_no
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_yes
import org.jetbrains.compose.resources.stringResource

/** Custom field filters combine with each other and the other list filters. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomFieldFilterRow(
    choices: List<TaskCustomFieldChoices>,
    selected: CustomFieldFilters,
    onFilter: (CustomFieldFilters) -> Unit,
) {
    if (choices.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        choices.forEach { choice ->
            val field = choice.field
            val selectedValue = selected.selected[field.id]
            val selectedOption = choice.options.firstOrNull { it.value == selectedValue }
            var expanded by rememberSaveable(field.id) { mutableStateOf(false) }
            Box {
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = selectedOption != null,
                    onClick = { expanded = true },
                    label = {
                        Text(
                            if (selectedOption == null) {
                                field.name
                            } else {
                                "${field.name}: ${filterOptionLabel(field.kind, selectedOption)}"
                            },
                        )
                    },
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.custom_field_filter_all)) },
                        onClick = {
                            expanded = false
                            onFilter(selected.select(field.id, null))
                        },
                    )
                    choice.options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(filterOptionLabel(field.kind, option)) },
                            onClick = {
                                expanded = false
                                onFilter(selected.select(field.id, option.value))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun filterOptionLabel(
    kind: FieldKind,
    option: TaskCustomFieldOption,
): String =
    when {
        kind == FieldKind.BOOLEAN && option.value == FieldValues.TRUE -> {
            stringResource(Res.string.custom_field_filter_yes)
        }

        kind == FieldKind.BOOLEAN && option.value == FieldValues.FALSE -> {
            stringResource(Res.string.custom_field_filter_no)
        }

        else -> {
            option.label
        }
    }
