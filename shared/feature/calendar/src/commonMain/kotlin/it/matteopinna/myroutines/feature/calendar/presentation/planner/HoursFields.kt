package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.availability_from
import it.matteopinna.myroutines.feature.calendar.resources.availability_to
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.planner_hours_ask
import it.matteopinna.myroutines.feature.calendar.resources.planner_hours_ok
import it.matteopinna.myroutines.feature.calendar.resources.planner_hours_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_rest_bed
import it.matteopinna.myroutines.feature.calendar.resources.planner_rest_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_rest_wake
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val USUAL_BED = LocalTime(23, 0)
private val USUAL_WAKE = LocalTime(7, 0)

/** Asked once for each day: from when to when to put tasks in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HoursQuestion(current: PlannerUiState, onConfirm: (DayHours) -> Unit) {
    if (!current.canPlan || current.hoursChosen) return
    val proposed = DayHours(current.availability.start, current.availability.end)
    var hours by remember(current.day, proposed) { mutableStateOf(proposed) }
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = AppTheme.spacing.cardPadding, vertical = AppTheme.spacing.tight),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.planner_hours_ask), style = MaterialTheme.typography.titleSmall)
        TimeButton(Res.string.availability_from, hours.start) { hours = hours.copy(start = it) }
        TimeButton(Res.string.availability_to, hours.end) { hours = hours.copy(end = it) }
        Button(onClick = { onConfirm(hours) }, enabled = hours.isValid()) {
            Text(stringResource(Res.string.planner_hours_ok))
        }
    }
}

/** The hours of the day shown and its rest, in the day's settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HoursAndRest(
    current: PlannerUiState,
    onHours: (DayHours) -> Unit,
    onRest: (Rest, BlockedScope) -> Unit,
) {
    val hours = DayHours(current.availability.start, current.availability.end)
    Text(stringResource(Res.string.planner_hours_title), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TimeButton(Res.string.availability_from, hours.start) { onHours(hours.copy(start = it)) }
        TimeButton(Res.string.availability_to, hours.end) { onHours(hours.copy(end = it)) }
    }
    RestFields(current.rest, onRest)
}

/** When to go to bed and get up, and for which days the change is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RestFields(rest: Rest?, onRest: (Rest, BlockedScope) -> Unit) {
    var days by remember { mutableStateOf(BlockedScope.EVERY_DAY) }
    Text(stringResource(Res.string.planner_rest_title), style = MaterialTheme.typography.titleSmall)
    DayScopeChips(days) { days = it }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TimeButton(Res.string.planner_rest_bed, rest?.bed, USUAL_BED) {
            onRest(Rest(it, rest?.wake ?: USUAL_WAKE), days)
        }
        TimeButton(Res.string.planner_rest_wake, rest?.wake, USUAL_WAKE) {
            onRest(Rest(rest?.bed ?: USUAL_BED, it), days)
        }
    }
}

/** The same two settings in a dialog, opened from the bar. */
@Composable
internal fun HoursDialog(
    current: PlannerUiState,
    onHours: (DayHours) -> Unit,
    onRest: (Rest, BlockedScope) -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) { HoursAndRest(current, onHours, onRest) }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.planner_hours_ok)) } },
    )
}

/** "dalle 09:00": the label and the time on one button, which opens the clock. */
@Composable
private fun TimeButton(
    label: StringResource,
    time: LocalTime?,
    initial: LocalTime = time ?: USUAL_WAKE,
    onPicked: (LocalTime) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val name = stringResource(label)
    OutlinedButton(onClick = { picking = true }) { Text("$name ${time?.let { timeText(it) } ?: "--:--"}") }
    if (picking) {
        TimePickDialog(name, time ?: initial, onDismiss = { picking = false }) { picked: LocalTime ->
            picking = false
            onPicked(picked)
        }
    }
}
