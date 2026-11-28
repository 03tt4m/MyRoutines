package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_context
import it.matteopinna.myroutines.feature.tasks.resources.editor_context_any
import it.matteopinna.myroutines.feature.tasks.resources.editor_energy
import it.matteopinna.myroutines.feature.tasks.resources.editor_energy_high
import it.matteopinna.myroutines.feature.tasks.resources.editor_energy_low
import it.matteopinna.myroutines.feature.tasks.resources.editor_energy_medium
import it.matteopinna.myroutines.feature.tasks.resources.editor_energy_unset
import it.matteopinna.myroutines.feature.tasks.resources.editor_fit_hint
import org.jetbrains.compose.resources.stringResource

/** Spec §3 Context/energy: both optional, and the Planner only uses them once set. */
@Composable
internal fun WorkFitSelectors(
    context: WorkContext?,
    energy: Energy?,
    onContext: (WorkContext?) -> Unit,
    onEnergy: (Energy?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        ContextSelector(context, onContext)
        EnergySelector(energy, onEnergy)
        Text(
            stringResource(Res.string.editor_fit_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ContextSelector(context: WorkContext?, onSelected: (WorkContext?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val any = stringResource(Res.string.editor_context_any)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(Res.string.editor_context),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(context?.label() ?: any)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                (listOf<WorkContext?>(null) + WorkContext.entries).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option?.label() ?: any) },
                        onClick = {
                            expanded = false
                            onSelected(option)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EnergySelector(energy: Energy?, onSelected: (Energy?) -> Unit) {
    val options = listOf(null, Energy.LOW, Energy.MEDIUM, Energy.HIGH)
    val labels =
        mapOf(
            null to stringResource(Res.string.editor_energy_unset),
            Energy.LOW to stringResource(Res.string.editor_energy_low),
            Energy.MEDIUM to stringResource(Res.string.editor_energy_medium),
            Energy.HIGH to stringResource(Res.string.editor_energy_high),
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_energy), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == energy,
                    onClick = { onSelected(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    label = { Text(labels.getValue(option), maxLines = 1) },
                )
            }
        }
    }
}
