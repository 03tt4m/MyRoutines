package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_confirm_all
import it.matteopinna.myroutines.feature.calendar.resources.planner_confirm_from_now
import it.matteopinna.myroutines.feature.calendar.resources.planner_essential_left
import it.matteopinna.myroutines.feature.calendar.resources.planner_late
import it.matteopinna.myroutines.feature.calendar.resources.planner_late_item
import it.matteopinna.myroutines.feature.calendar.resources.planner_overload
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_apply
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_later
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_move
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_no_room
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_started_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_no_time
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_over
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_over_way
import org.jetbrains.compose.resources.stringResource

/** What needs attention about the plan; nothing at all when all is well. */
@Composable
internal fun PlanAlerts(
    state: PlannerUiState,
    onApplyReplanning: () -> Unit,
    onDismissReplanning: () -> Unit,
) {
    val plan = state.plan
    val quiet =
        listOf(state.late, state.tripAlerts, plan.essentialLeft, state.replanning).all { it.isEmpty() } &&
            plan.deficitMinutes <= 0
    if (!state.canPlan || quiet) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        if (state.late.isNotEmpty()) LateWarning(state)
        state.tripAlerts.forEach { TripWarning(it) }
        if (plan.deficitMinutes > 0) {
            Warning(
                stringResource(Res.string.planner_overload, durationText(plan.deficitMinutes)),
                AppTheme.semanticColors.warning,
            )
        }
        if (plan.essentialLeft.isNotEmpty()) {
            Warning(
                stringResource(
                    Res.string.planner_essential_left,
                    plan.essentialLeft.joinToString(", ") { it.candidate.title },
                ),
                AppTheme.semanticColors.negative,
            )
        }
        if (state.replanning.isNotEmpty()) Replanning(state, onApplyReplanning, onDismissReplanning)
    }
}

/** Fixes every proposed time, so the Planner stops moving them. */
@Composable
internal fun ConfirmPlanButton(state: PlannerUiState, onConfirmAll: () -> Unit) {
    if (!state.canPlan || state.plan.blocks.none { !it.scored.candidate.forGoal }) return
    val started = state.day == state.today
    OutlinedButton(onClick = onConfirmAll) {
        Text(stringResource(if (started) Res.string.planner_confirm_from_now else Res.string.planner_confirm_all))
    }
    if (started) {
        Text(
            stringResource(Res.string.planner_started_hint, timeText(state.now.time)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The tasks that will end after their hard deadline, each with it. */
@Composable
private fun LateWarning(state: PlannerUiState) {
    val parts = mutableListOf<String>()
    for (late in state.late) {
        val minute = late.deadline.minute
        val day = shortDateLabel(late.deadline.date, state.today)
        val deadline = if (minute == null) day else "$day ${timeText(minute.toTime())}"
        parts += stringResource(Res.string.planner_late_item, late.title, deadline)
    }
    Warning(stringResource(Res.string.planner_late, parts.joinToString("; ")), AppTheme.semanticColors.negative)
}

@Composable
private fun TripWarning(alert: TripAlert) {
    val text =
        when (alert) {
            is TripAlert.NoTime -> {
                stringResource(
                    Res.string.planner_trip_no_time,
                    alert.from,
                    alert.to,
                    durationText(alert.needed),
                    durationText(alert.available),
                )
            }

            is TripAlert.OverTrip -> {
                stringResource(Res.string.planner_trip_over, alert.title, alert.trip)
            }

            is TripAlert.OverWay -> {
                stringResource(Res.string.planner_trip_over_way, alert.title, alert.destination)
            }
        }
    Warning(text, AppTheme.semanticColors.warning)
}

/** Late tasks that do not fit the day, and the next day with room for each: applied only on request. */
@Composable
private fun Replanning(state: PlannerUiState, onApply: () -> Unit, onDismiss: () -> Unit) {
    val moves = state.replanning
    val placed = moves.filter { it.day != null }
    val parts = mutableListOf<String>()
    for (move in moves) {
        val day = move.day
        parts +=
            if (day == null) {
                stringResource(Res.string.planner_replan_no_room, move.candidate.title)
            } else {
                stringResource(Res.string.planner_replan_move, move.candidate.title, shortDateLabel(day, state.today))
            }
    }
    val proposal = parts.joinToString("; ")
    Warning(stringResource(Res.string.planner_replan_title, moves.size, proposal), AppTheme.semanticColors.warning)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (placed.isNotEmpty()) {
            OutlinedButton(
                onClick = onApply,
            ) { Text(stringResource(Res.string.planner_replan_apply)) }
        }
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.planner_replan_later)) }
    }
}

@Composable
internal fun Warning(text: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
