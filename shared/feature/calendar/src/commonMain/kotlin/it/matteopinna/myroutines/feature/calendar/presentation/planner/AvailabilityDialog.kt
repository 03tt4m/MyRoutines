package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Reason
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.availability_buffer
import it.matteopinna.myroutines.feature.calendar.resources.availability_capacity
import it.matteopinna.myroutines.feature.calendar.resources.availability_default
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.planner_availability
import it.matteopinna.myroutines.feature.calendar.resources.reason_asap
import it.matteopinna.myroutines.feature.calendar.resources.reason_context_elsewhere
import it.matteopinna.myroutines.feature.calendar.resources.reason_context_here
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_soon
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_this_week
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_energy_fits
import it.matteopinna.myroutines.feature.calendar.resources.reason_energy_too_high
import it.matteopinna.myroutines.feature.calendar.resources.reason_essential
import it.matteopinna.myroutines.feature.calendar.resources.reason_goal_at_risk
import it.matteopinna.myroutines.feature.calendar.resources.reason_goal_off_track
import it.matteopinna.myroutines.feature.calendar.resources.reason_hard_deadline
import it.matteopinna.myroutines.feature.calendar.resources.reason_in_progress
import it.matteopinna.myroutines.feature.calendar.resources.reason_optional
import it.matteopinna.myroutines.feature.calendar.resources.reason_overdue
import it.matteopinna.myroutines.feature.calendar.resources.reason_planned_earlier
import it.matteopinna.myroutines.feature.calendar.resources.reason_planned_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_preferred_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_priority
import it.matteopinna.myroutines.feature.calendar.resources.reason_unblocks
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun AvailabilityDialog(
    initial: Availability,
    onDismiss: () -> Unit,
    onSave: (Availability) -> Unit,
) {
    var capacity by remember { mutableFloatStateOf(initial.capacityPercent.toFloat()) }
    var buffer by remember { mutableFloatStateOf(initial.bufferMinutes.toFloat()) }
    var defaultMinutes by remember { mutableFloatStateOf(initial.defaultTaskMinutes.toFloat()) }
    val draft =
        initial.copy(
            capacityPercent = capacity.roundToInt(),
            bufferMinutes = buffer.roundToInt(),
            defaultTaskMinutes = defaultMinutes.roundToInt(),
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.planner_availability)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.availability_capacity, draft.capacityPercent))
                Slider(value = capacity, onValueChange = { capacity = it }, valueRange = 10f..100f, steps = 17)
                Text(stringResource(Res.string.availability_buffer, draft.bufferMinutes))
                Slider(value = buffer, onValueChange = { buffer = it }, valueRange = 0f..30f, steps = 5)
                Text(stringResource(Res.string.availability_default, draft.defaultTaskMinutes))
                Slider(
                    value = defaultMinutes,
                    onValueChange = { defaultMinutes = it },
                    valueRange = 15f..120f,
                    steps = 6,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }, enabled = draft.isValid()) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** "4 h 25 min", "45 min", "2 h". */
internal fun durationText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

internal fun Reason.label(): StringResource =
    when (this) {
        Reason.OVERDUE -> Res.string.reason_overdue
        Reason.DUE_TODAY -> Res.string.reason_due_today
        Reason.HARD_DEADLINE -> Res.string.reason_hard_deadline
        Reason.DUE_SOON -> Res.string.reason_due_soon
        Reason.DUE_THIS_WEEK -> Res.string.reason_due_this_week
        Reason.PLANNED_TODAY -> Res.string.reason_planned_today
        Reason.PLANNED_EARLIER -> Res.string.reason_planned_earlier
        Reason.PREFERRED_TODAY -> Res.string.reason_preferred_today
        Reason.ASAP -> Res.string.reason_asap
        Reason.PRIORITY -> Res.string.reason_priority
        Reason.IN_PROGRESS -> Res.string.reason_in_progress
        Reason.ESSENTIAL -> Res.string.reason_essential
        Reason.OPTIONAL -> Res.string.reason_optional
        Reason.GOAL_OFF_TRACK -> Res.string.reason_goal_off_track
        Reason.GOAL_AT_RISK -> Res.string.reason_goal_at_risk
        Reason.CONTEXT_HERE -> Res.string.reason_context_here
        Reason.CONTEXT_ELSEWHERE -> Res.string.reason_context_elsewhere
        Reason.ENERGY_FITS -> Res.string.reason_energy_fits
        Reason.ENERGY_TOO_HIGH -> Res.string.reason_energy_too_high
        Reason.UNBLOCKS -> Res.string.reason_unblocks
    }
