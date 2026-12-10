package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.quick_day
import it.matteopinna.myroutines.feature.calendar.resources.quick_duration
import it.matteopinna.myroutines.feature.calendar.resources.quick_no_time
import it.matteopinna.myroutines.feature.calendar.resources.quick_start
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

internal const val STEP_MINUTES = 15
private const val HOUR = 60
private const val LAST_START = 24 * HOUR - STEP_MINUTES
private const val USUAL_HOUR = 9
private val LABEL_WIDTH = 72.dp

@Composable
internal fun DayLine(day: LocalDate, today: LocalDate, onDay: (LocalDate) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    Line(stringResource(Res.string.quick_day)) {
        OutlinedButton(onClick = { picking = true }) { Text(day.longLabel(today)) }
    }
    if (picking) {
        DatePickDialog(day, onDismiss = { picking = false }) {
            picking = false
            onDay(it)
        }
    }
}

/** The start: a quarter earlier or later with one tap, or any time from the clock. */
@Composable
internal fun StartLine(minute: Int?, onMinute: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.quick_start)
    val time = minute?.let { LocalTime(it / HOUR, it % HOUR) }
    Line(label) {
        Step("−$STEP_MINUTES", minute != null) { onMinute(((minute ?: 0) - STEP_MINUTES).coerceAtLeast(0)) }
        OutlinedButton(onClick = { picking = true }) {
            Text(time?.let { timeText(it) } ?: stringResource(Res.string.quick_no_time))
        }
        Step("+$STEP_MINUTES", minute != null) { onMinute(((minute ?: 0) + STEP_MINUTES).coerceAtMost(LAST_START)) }
    }
    if (picking) {
        TimePickDialog(label, time ?: LocalTime(USUAL_HOUR, 0), onDismiss = { picking = false }) {
            picking = false
            onMinute(it.hour * HOUR + it.minute)
        }
    }
}

@Composable
internal fun DurationLine(minutes: Int, onMinutes: (Int) -> Unit) {
    Line(stringResource(Res.string.quick_duration)) {
        Step("−$STEP_MINUTES", minutes > STEP_MINUTES) {
            onMinutes((minutes - STEP_MINUTES).coerceAtLeast(STEP_MINUTES))
        }
        Text(durationText(minutes), style = MaterialTheme.typography.bodyLarge)
        Step("+$STEP_MINUTES", true) { onMinutes(minutes + STEP_MINUTES) }
    }
}

@Composable
private fun Step(text: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) { Text(text) }
}

@Composable
private fun Line(label: String, content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LABEL_WIDTH),
        )
        content()
    }
}
