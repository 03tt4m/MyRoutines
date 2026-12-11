package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_last_weekday
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_position
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_set_position
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

/** Google's monthly patterns: the nth weekday, or the nth of some days. */
@Composable
internal fun MonthlyPatternFields(
    recurrence: Recurrence,
    startDay: DayOfWeek,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    OrdinalWeekdayChips(recurrence, startDay, setRecurrence)
    SetPositionChips(recurrence, setRecurrence)
    if (recurrence.weekdayOrdinal != null || recurrence.bySetPosition != null) {
        PatternDayChips(recurrence, setRecurrence)
    }
}

/** First, second or last given weekday of the month. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrdinalWeekdayChips(
    recurrence: Recurrence,
    startDay: DayOfWeek,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    Text(stringResource(Res.string.event_repeat_ordinal), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        MONTHLY_ORDINALS.forEach { (position, label) ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = recurrence.weekdayOrdinal == position && recurrence.bySetPosition == null,
                onClick = {
                    setRecurrence {
                        it.copy(
                            days = setOf(it.days.singleOrNull() ?: startDay),
                            weekdayOrdinal = position,
                            bySetPosition = null,
                        )
                    }
                },
                label = { Text(stringResource(label)) },
            )
        }
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = recurrence.bySetPosition == -1,
            onClick = {
                setRecurrence {
                    it.copy(
                        days = WEEKDAYS,
                        weekdayOrdinal = null,
                        bySetPosition = -1,
                    )
                }
            },
            label = { Text(stringResource(Res.string.event_repeat_last_weekday)) },
        )
    }
}

/** Which one, among the matching days of the month. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetPositionChips(
    recurrence: Recurrence,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    Text(stringResource(Res.string.event_repeat_set_position), style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        MONTHLY_POSITIONS.forEach { position ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = recurrence.bySetPosition == position,
                onClick = {
                    setRecurrence {
                        it.copy(
                            days = it.days.ifEmpty { WEEKDAYS },
                            weekdayOrdinal = null,
                            bySetPosition = position,
                        )
                    }
                },
                label = { Text(stringResource(Res.string.event_repeat_position, position)) },
            )
        }
    }
}

/** The weekdays the monthly pattern picks from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PatternDayChips(
    recurrence: Recurrence,
    setRecurrence: ((Recurrence) -> Recurrence) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        DayOfWeek.entries.forEach { day ->
            val selected = day in recurrence.days
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected,
                onClick = {
                    setRecurrence {
                        val next = if (selected) it.days - day else it.days + day
                        it.copy(
                            days =
                                if (it.weekdayOrdinal != null) {
                                    setOf(day)
                                } else {
                                    next
                                },
                            bySetPosition = if (next.isEmpty()) null else it.bySetPosition,
                        )
                    }
                },
                label = { Text(day.shortName()) },
            )
        }
    }
}

private val MONTHLY_POSITIONS = listOf(1, 2, 3, 4, 5, -1, -2, -3, -4, -5)

private val WEEKDAYS =
    setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
