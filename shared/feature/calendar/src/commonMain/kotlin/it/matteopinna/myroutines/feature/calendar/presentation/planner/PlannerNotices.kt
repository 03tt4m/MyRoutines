package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_notices_hide
import it.matteopinna.myroutines.feature.calendar.resources.planner_notices_show
import org.jetbrains.compose.resources.stringResource

/** What the Planner has to say about the day: the alerts, the move suggestions and the hours question. */
internal fun PlannerUiState.noticeCount(): Int {
    val alerts =
        canPlan &&
            (
                listOf(
                    late,
                    tripAlerts,
                    plan.essentialLeft,
                    replanning,
                ).any { it.isNotEmpty() } || plan.deficitMinutes > 0
            )
    val hours = canPlan && !hoursChosen
    return (if (alerts) 1 else 0) + moves.size + (if (hours) 1 else 0)
}

/** Tasks already fixed in the day: what the plan can count on and does not move. */
internal fun PlannerUiState.scheduledCount(): Int = timeline.count { !it.proposed }

/** Tasks the plan still has to fit, without a time yet. */
internal fun PlannerUiState.toPlaceCount(): Int =
    ranked.count { (scored, block) ->
        block == null &&
            !scored.candidate.forGoal
    }

/**
 * On a phone the notices stay behind one line, so the day itself is what fills the screen; tapping it opens them
 * all. On a wide window they are shown as they always were.
 */
@Composable
internal fun PlannerNotices(current: PlannerUiState, wide: Boolean, content: @Composable () -> Unit) {
    val count = current.noticeCount()
    if (wide) {
        content()
        return
    }
    if (count == 0) return
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = AppTheme.spacing.tight)) {
        TextButton(onClick = { open = !open }) {
            Text(
                stringResource(if (open) Res.string.planner_notices_hide else Res.string.planner_notices_show, count),
            )
        }
        if (open) content()
    }
}
