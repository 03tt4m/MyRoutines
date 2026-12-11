package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.withFrequency
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

// Repetition fields of the event editor and the dialog that asks which occurrences change.

/** How [event] repeats. [frequencies] are the choices: a whole Google series cannot stop repeating (step 22g). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecurrenceFields(
    event: CalendarEvent,
    today: LocalDate,
    frequencies: List<Frequency> = Frequency.entries,
    advancedGoogle: Boolean = false,
    onChange: ((CalendarEvent) -> CalendarEvent) -> Unit,
) {
    val recurrence = event.recurrence
    Text(stringResource(Res.string.event_repeat), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        frequencies.forEach { option ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = option == recurrence.frequency,
                onClick = { onChange { it.withFrequency(option) } },
                label = { Text(stringResource(option.label())) },
            )
        }
    }
    if (!recurrence.repeats) return

    fun setRecurrence(transform: (Recurrence) -> Recurrence) =
        onChange {
            it.copy(
                recurrence = transform(it.recurrence),
            )
        }

    IntervalRow(recurrence, ::setRecurrence)
    if (recurrence.frequency == Frequency.WEEKLY) WeeklyDayChips(recurrence, ::setRecurrence)
    if (advancedGoogle && recurrence.frequency == Frequency.MONTHLY) {
        MonthlyPatternFields(recurrence, event.startDate.dayOfWeek, ::setRecurrence)
    }
    if (advancedGoogle) CountField(recurrence, ::setRecurrence)
    UntilRow(recurrence, event.startDate, today, ::setRecurrence)
}
