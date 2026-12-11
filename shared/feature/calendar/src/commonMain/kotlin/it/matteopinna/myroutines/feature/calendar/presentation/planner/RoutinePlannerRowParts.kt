package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_done
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_resume
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_running
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_start
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_use
import org.jetbrains.compose.resources.stringResource

/** Title with its status, and what can be done with the routine on this day. */
@Composable
internal fun RoutineRowHeader(
    item: PlannerRoutineItem,
    isToday: Boolean,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onOpenRoutines: () -> Unit,
) {
    val routine = item.advice.routine
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onOpenRoutines)) {
            Text(
                routine.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            statusText(item)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        RoutineRowAction(item, isToday, onStart, onResume)
    }
}

@Composable
private fun statusText(item: PlannerRoutineItem): String? {
    val routine = item.advice.routine
    return when {
        routine.activeRunId != null -> {
            val activeLabel = stringResource((routine.activeVariant ?: routine.defaultVariant).label())
            stringResource(Res.string.planner_routine_running, activeLabel)
        }

        routine.doneOnDay -> {
            stringResource(Res.string.planner_routine_done)
        }

        else -> {
            item.effectiveMinutes?.let { durationText(it) }
        }
    }
}

@Composable
private fun RoutineRowAction(
    item: PlannerRoutineItem,
    isToday: Boolean,
    onStart: () -> Unit,
    onResume: () -> Unit,
) {
    val routine = item.advice.routine
    when {
        routine.doneOnDay -> {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AppTheme.semanticColors.positive)
        }

        isToday && routine.activeRunId != null -> {
            OutlinedButton(onClick = onResume) { Text(stringResource(Res.string.planner_routine_resume)) }
        }

        isToday -> {
            val selectedLabel = stringResource(item.selectedVariant.label())
            OutlinedButton(onClick = onStart) {
                Text(stringResource(Res.string.planner_routine_start, selectedLabel))
            }
        }
    }
}

/** The versions to choose from, while the routine has not been started or done. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutineVariantChips(
    item: PlannerRoutineItem,
    onSelectVariant: (RoutineVariant) -> Unit,
) {
    val routine = item.advice.routine
    if (routine.doneOnDay || routine.activeRunId != null || routine.availableVariants.size <= 1) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        RoutineVariant.entries
            .filter { it in routine.availableVariants }
            .forEach { variant ->
                val minutes = routine.minutesFor(variant)
                val name = stringResource(variant.label())
                val chipLabel = if (minutes != null) "$name · ${durationText(minutes)}" else name
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = variant == item.selectedVariant,
                    onClick = { onSelectVariant(variant) },
                    label = { Text(chipLabel) },
                )
            }
    }
}

/** Why another version is suggested, with a button to take it. */
@Composable
internal fun RoutineAdviceRow(
    text: String,
    suggested: RoutineVariant,
    canUse: Boolean,
    onSelectVariant: (RoutineVariant) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (canUse) {
            TextButton(onClick = { onSelectVariant(suggested) }) {
                Text(stringResource(Res.string.planner_routine_use, stringResource(suggested.label())))
            }
        }
    }
}
