package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.BlockedHoursSection
import it.matteopinna.myroutines.feature.calendar.presentation.planner.RestFields
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.week_day_keep
import it.matteopinna.myroutines.feature.calendar.resources.week_day_planner
import it.matteopinna.myroutines.feature.calendar.resources.week_rest
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** What a day of the week can open. */
internal class DayActions(
    val openPlanner: (LocalDate) -> Unit,
    val keepFree: (LocalDate) -> Unit,
)

/** The rest and the kept-free times of one day. */
data class DayKept(
    val rest: Rest?,
    val blocked: List<IntRange>,
    val names: Map<IntRange, String>,
)

/** What the day keeps free: "Riposo 23:00-07:00 · Pausa 13:00-14:00". Nothing when nothing is set. */
@Composable
internal fun KeptLine(kept: DayKept) {
    val rest = kept.rest?.let { stringResource(Res.string.week_rest, "${timeText(it.bed)}-${timeText(it.wake)}") }
    val blocks =
        kept.blocked.sortedBy { it.first }.map { range ->
            val hours = "${clock(range.first)}-${clock(range.last)}"
            kept.names[range]?.let { "$it $hours" } ?: hours
        }
    val parts = listOfNotNull(rest) + blocks
    if (parts.isEmpty()) return
    Text(
        parts.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun clock(minute: Int): String = if (minute >= MINUTES_PER_DAY) "24:00" else timeText(minute.toTime())

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayButtons(day: LocalDate, actions: DayActions) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TextButton(onClick = { actions.keepFree(day) }) { Text(stringResource(Res.string.week_day_keep)) }
        TextButton(onClick = { actions.openPlanner(day) }) { Text(stringResource(Res.string.week_day_planner)) }
    }
}

/** Rest and kept-free times of [day], with the same fields as the Planner. */
@Composable
internal fun DayKeptDialog(day: LocalDate, viewModel: WeekPlanViewModel, onClose: () -> Unit) {
    // Remembered: a new flow at every redraw would show the fields empty for a moment.
    val kept by remember(day) { viewModel.observeDayKept(day) }.collectAsStateWithLifecycle(null)
    val shown = kept ?: return
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(day.longLabel(day)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                RestFields(shown.rest) { rest, days -> viewModel.setRest(day, rest, days) }
                BlockedHoursSection(shown.blocked) { ranges, days -> viewModel.setBlocked(day, ranges, days, shown) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
    )
}
