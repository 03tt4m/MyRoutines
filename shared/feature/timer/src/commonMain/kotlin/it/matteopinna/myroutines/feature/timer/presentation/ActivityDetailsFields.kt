package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.details_energy
import it.matteopinna.myroutines.feature.timer.resources.details_hide
import it.matteopinna.myroutines.feature.timer.resources.details_quality
import it.matteopinna.myroutines.feature.timer.resources.details_quantity
import it.matteopinna.myroutines.feature.timer.resources.details_show
import it.matteopinna.myroutines.feature.timer.resources.details_unit
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** "Dettagli", closed unless the activity already has some: quantity, quality, energy and what it counts for. */
@Composable
internal fun ActivityDetailsFields(form: ActivityExtrasForm, options: List<AttributionOption>) {
    var open by remember { mutableStateOf(form.hasContent) }
    TextButton(onClick = { open = !open }) {
        Text(stringResource(if (open) Res.string.details_hide else Res.string.details_show))
    }
    if (!open) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        QuantityRow(form)
        Levels(Res.string.details_quality, EntryDetails.QUALITY, form.quality) { form.quality = it }
        Levels(Res.string.details_energy, EntryDetails.ENERGY, form.energy) { form.energy = it }
        AttributionFields(form, options)
    }
}

@Composable
private fun QuantityRow(form: ActivityExtrasForm) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedTextField(
            value = form.quantity,
            onValueChange = { form.quantity = it },
            label = { Text(stringResource(Res.string.details_quantity)) },
            isError = !form.details.isValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = form.unit,
            onValueChange = { form.unit = it },
            label = { Text(stringResource(Res.string.details_unit)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

/** One choice among [levels]; tapping the chosen one clears it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Levels(label: StringResource, levels: IntRange, selected: Int?, onSelected: (Int?) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            levels.forEach { level ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = selected == level,
                    onClick = { onSelected(level.takeIf { selected != level }) },
                    label = { Text(level.toString()) },
                )
            }
        }
    }
}
