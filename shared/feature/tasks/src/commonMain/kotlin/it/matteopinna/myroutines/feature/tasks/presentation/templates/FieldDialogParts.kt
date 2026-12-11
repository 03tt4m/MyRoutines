package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.field_formula
import it.matteopinna.myroutines.feature.tasks.resources.field_formula_hint
import it.matteopinna.myroutines.feature.tasks.resources.field_kind
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_fixed
import it.matteopinna.myroutines.feature.tasks.resources.field_options
import it.matteopinna.myroutines.feature.tasks.resources.field_target
import org.jetbrains.compose.resources.stringResource

private const val OPTION_LINES = 3

/** The kind is chosen only for a new field; afterwards it is shown as fixed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FieldKindPicker(
    selected: FieldKind,
    isNew: Boolean,
    onSelected: (FieldKind) -> Unit,
) {
    Text(stringResource(Res.string.field_kind), style = MaterialTheme.typography.bodyLarge)
    if (isNew) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FieldKind.entries.forEach { kind ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = selected == kind,
                    onClick = { onSelected(kind) },
                    label = { Text(stringResource(kind.label())) },
                )
            }
        }
    } else {
        Text(
            stringResource(selected.label()) + ". " + stringResource(Res.string.field_kind_fixed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SelectOptionsField(
    options: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = options,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.field_options)) },
        minLines = OPTION_LINES,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The formula and, as chips, the numeric fields that can be inserted into it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FormulaFields(
    field: CustomField,
    numericNames: List<String>,
    onChange: (CustomField) -> Unit,
) {
    OutlinedTextField(
        value = field.formula,
        onValueChange = { onChange(field.copy(formula = it)) },
        label = { Text(stringResource(Res.string.field_formula)) },
        supportingText = { Text(stringResource(Res.string.field_formula_hint)) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (numericNames.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            numericNames.forEach { name ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = false,
                    onClick = { onChange(field.copy(formula = (field.formula.trimEnd() + " {$name}").trim())) },
                    label = { Text(name) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinkTargetPicker(
    selected: LinkTarget?,
    onSelected: (LinkTarget) -> Unit,
) {
    Text(stringResource(Res.string.field_target), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        LinkTarget.entries.forEach { target ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == target,
                onClick = { onSelected(target) },
                label = { Text(stringResource(target.label())) },
            )
        }
    }
}
