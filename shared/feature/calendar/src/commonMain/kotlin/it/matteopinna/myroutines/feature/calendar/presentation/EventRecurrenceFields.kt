package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.withFrequency
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.event_interval_less
import it.matteopinna.myroutines.feature.calendar.resources.event_interval_more
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_clear
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_count
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_count_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_forever
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_last_weekday
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_1
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_2
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_3
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_4
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_5
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_last
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_position
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_set_position
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_until
import it.matteopinna.myroutines.feature.calendar.resources.interval_days
import it.matteopinna.myroutines.feature.calendar.resources.interval_months
import it.matteopinna.myroutines.feature.calendar.resources.interval_weeks
import it.matteopinna.myroutines.feature.calendar.resources.interval_years
import it.matteopinna.myroutines.feature.calendar.resources.scope_all
import it.matteopinna.myroutines.feature.calendar.resources.scope_following
import it.matteopinna.myroutines.feature.calendar.resources.scope_this
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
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
    if (recurrence.frequency == Frequency.WEEKLY) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
            DayOfWeek.entries.forEach { day ->
                val selected = day in recurrence.days
                FilterChip(
                    selected = selected,
                    onClick = { setRecurrence { it.copy(days = if (selected) it.days - day else it.days + day) } },
                    label = { Text(day.shortName()) },
                )
            }
        }
    }
    if (advancedGoogle && recurrence.frequency == Frequency.MONTHLY) {
        Text(stringResource(Res.string.event_repeat_ordinal), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
            MONTHLY_ORDINALS.forEach { (position, label) ->
                FilterChip(
                    selected = recurrence.weekdayOrdinal == position && recurrence.bySetPosition == null,
                    onClick = {
                        setRecurrence {
                            it.copy(
                                days = setOf(it.days.singleOrNull() ?: event.startDate.dayOfWeek),
                                weekdayOrdinal = position,
                                bySetPosition = null,
                            )
                        }
                    },
                    label = { Text(stringResource(label)) },
                )
            }
            FilterChip(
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
        Text(stringResource(Res.string.event_repeat_set_position), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
            MONTHLY_POSITIONS.forEach { position ->
                FilterChip(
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
        if (recurrence.weekdayOrdinal != null || recurrence.bySetPosition != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
                DayOfWeek.entries.forEach { day ->
                    val selected = day in recurrence.days
                    FilterChip(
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
    }
    if (advancedGoogle) {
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
        DatePickDialog(recurrence.until ?: event.startDate, onDismiss = { pickingUntil = false }) { day ->
            pickingUntil = false
            setRecurrence { it.copy(until = day, count = null) }
        }
    }
}

private val MONTHLY_ORDINALS =
    listOf(
        1 to Res.string.event_repeat_ordinal_1,
        2 to Res.string.event_repeat_ordinal_2,
        3 to Res.string.event_repeat_ordinal_3,
        4 to Res.string.event_repeat_ordinal_4,
        5 to Res.string.event_repeat_ordinal_5,
        -1 to Res.string.event_repeat_ordinal_last,
    )
private val MONTHLY_POSITIONS = listOf(1, 2, 3, 4, 5, -1, -2, -3, -4, -5)
private val WEEKDAYS =
    setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

@Composable
private fun intervalText(recurrence: Recurrence): String {
    val plural =
        when (recurrence.frequency) {
            Frequency.WEEKLY -> Res.plurals.interval_weeks
            Frequency.MONTHLY -> Res.plurals.interval_months
            Frequency.YEARLY -> Res.plurals.interval_years
            else -> Res.plurals.interval_days
        }
    return pluralStringResource(plural, recurrence.interval, recurrence.interval)
}

@Composable
internal fun ScopeDialog(title: String, onDismiss: () -> Unit, onScope: (EditScope) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                TextButton(onClick = { onScope(EditScope.THIS) }) { Text(stringResource(Res.string.scope_this)) }
                TextButton(
                    onClick = { onScope(EditScope.FOLLOWING) },
                ) { Text(stringResource(Res.string.scope_following)) }
                TextButton(onClick = { onScope(EditScope.ALL) }) { Text(stringResource(Res.string.scope_all)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
