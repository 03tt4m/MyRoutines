package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_use
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_hide
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_show
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_tip
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_title
import org.jetbrains.compose.resources.stringResource

/**
 * Shows routine variant suggestions and per-day variant selectors inside the Planner summary.
 * The routine template itself is never overwritten: choices apply to the selected day only.
 */
@Composable
internal fun RoutinePlannerPanel(
    routines: List<PlannerRoutineItem>,
    isToday: Boolean,
    onSelectVariant: (String, RoutineVariant) -> Unit,
    onStartRoutine: (String, RoutineVariant) -> Unit,
    onResumeRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
) {
    if (routines.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val pendingSuggestions =
        routines.filter { it.advice.differsFromDefault && it.selectedVariant != it.advice.suggested }

    if (!expanded) {
        pendingSuggestions.forEach { item ->
            val advice = item.advice
            val variantName = stringResource(advice.suggested.label())
            val reasonText = advice.reasons.map { stringResource(it.label()) }.joinToString(", ")
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(Res.string.planner_routines_tip, advice.routine.title, variantName, reasonText),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { onSelectVariant(advice.routine.routineId, advice.suggested) },
                ) {
                    Text(stringResource(Res.string.planner_routine_use, variantName))
                }
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { expanded = !expanded }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.planner_routines_title, routines.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(if (expanded) Res.string.planner_routines_hide else Res.string.planner_routines_show),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }

    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            routines.forEach { item ->
                RoutinePlannerRow(
                    item = item,
                    isToday = isToday,
                    onSelectVariant = { onSelectVariant(item.advice.routine.routineId, it) },
                    onStart = { onStartRoutine(item.advice.routine.routineId, item.selectedVariant) },
                    onResume = {
                        item.advice.routine.activeRunId
                            ?.let(onResumeRun)
                    },
                    onOpenRoutines = onOpenRoutines,
                )
            }
        }
    }
}
