package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_interval_less
import it.matteopinna.myroutines.feature.calendar.resources.event_interval_more
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_clear
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_count
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_count_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_forever
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_until
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Every how many days, weeks, months or years. */
@Composable
internal fun IntervalRow(
    recurrence: Recurrence,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(intervalText(recurrence), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(
            onClick = { setRecurrence { it.copy(interval = it.interval - 1) } },
            enabled =
                recurrence.interval > 1,
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.event_interval_more))
        }
        IconButton(
            onClick = { setRecurrence { it.copy(interval = it.interval + 1) } },
            enabled = recurrence.interval < Recurrence.MAX_INTERVAL,
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.event_interval_less))
        }
    }
}

/** The days of a weekly series. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeeklyDayChips(
    recurrence: Recurrence,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        DayOfWeek.entries.forEach { day ->
            val selected = day in recurrence.days
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected,
                onClick = { setRecurrence { it.copy(days = if (selected) it.days - day else it.days + day) } },
                label = { Text(day.shortName()) },
            )
        }
    }
}

/** How many occurrences, instead of an end date. */
@Composable
internal fun CountField(
    recurrence: Recurrence,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    OutlinedTextField(
        value = recurrence.count?.toString().orEmpty(),
        onValueChange = { value ->
            val count = value.filter(Char::isDigit).take(5).toIntOrNull()
            setRecurrence { it.copy(count = count, until = if (count == null) it.until else null) }
        },
        label = { Text(stringResource(Res.string.event_repeat_count)) },
        supportingText = { Text(stringResource(Res.string.event_repeat_count_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Until when the series repeats. */
@Composable
internal fun UntilRow(
    recurrence: Recurrence,
    startDate: LocalDate,
    today: LocalDate,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    var pickingUntil by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.event_repeat_until),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { pickingUntil = true }) {
            Text(
                recurrence.until?.let { shortDateLabel(it, today) }
                    ?: stringResource(Res.string.event_repeat_forever),
            )
        }
        if (recurrence.until != null) {
            IconButton(onClick = { setRecurrence { it.copy(until = null) } }) {
                Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.event_repeat_clear))
            }
        }
    }
    if (pickingUntil) {
        DatePickDialog(recurrence.until ?: startDate, onDismiss = { pickingUntil = false }) { day ->
            pickingUntil = false
            setRecurrence { it.copy(until = day, count = null) }
        }
    }
}
