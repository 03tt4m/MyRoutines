package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_situation
import it.matteopinna.myroutines.feature.calendar.resources.planner_where
import it.matteopinna.myroutines.feature.calendar.resources.planner_where_any
import it.matteopinna.myroutines.feature.calendar.resources.planner_where_done
import org.jetbrains.compose.resources.stringResource

/**
 * Energy and places for the day (spec §7 inputs). Both start empty and change nothing until set; tapping
 * the chosen energy again clears it. The places menu stays open while the user ticks several.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SituationRow(situation: DaySituation, onChange: (DaySituation) -> Unit) {
    var choosingPlaces by remember { mutableStateOf(false) }
    Text(
        stringResource(Res.string.planner_situation),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Energy.entries.forEach { energy ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = situation.energy == energy,
                onClick = { onChange(situation.copy(energy = energy.takeIf { situation.energy != it })) },
                label = { Text(energy.label()) },
            )
        }
        Box {
            val places =
                WorkContext.entries
                    .filter { it in situation.contexts }
                    .map { it.label() }
                    .ifEmpty { listOf(stringResource(Res.string.planner_where_any)) }
            TextButton(onClick = { choosingPlaces = true }) {
                Text(stringResource(Res.string.planner_where) + ": " + places.joinToString(", "))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = choosingPlaces, onDismissRequest = { choosingPlaces = false }) {
                WorkContext.entries.forEach { context ->
                    val checked = context in situation.contexts
                    val toggle = {
                        val contexts = if (checked) situation.contexts - context else situation.contexts + context
                        onChange(situation.copy(contexts = contexts))
                    }
                    DropdownMenuItem(
                        text = { Text(context.label()) },
                        leadingIcon = { Checkbox(checked = checked, onCheckedChange = { toggle() }) },
                        onClick = toggle,
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.planner_where_done)) },
                    onClick = { choosingPlaces = false },
                )
            }
        }
    }
}
