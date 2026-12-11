package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.editor_days
import it.matteopinna.myroutines.feature.routines.resources.schedule_daily
import it.matteopinna.myroutines.feature.routines.resources.schedule_every_days
import it.matteopinna.myroutines.feature.routines.resources.schedule_every_week
import it.matteopinna.myroutines.feature.routines.resources.schedule_every_weeks
import it.matteopinna.myroutines.feature.routines.resources.schedule_from
import it.matteopinna.myroutines.feature.routines.resources.schedule_from_pick
import it.matteopinna.myroutines.feature.routines.resources.schedule_manual
import it.matteopinna.myroutines.feature.routines.resources.schedule_title
import it.matteopinna.myroutines.feature.routines.resources.schedule_weekly
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val RoutineSchedule.kind: ScheduleKind
    get() =
        when {
            unit == RepeatUnit.DAY -> ScheduleKind.DAILY
            days.isEmpty() -> ScheduleKind.MANUAL
            else -> ScheduleKind.WEEKLY
        }

/**
 * Spec §4 Scheduling/triggers, step 4b: weekdays every N weeks, every N days from a date, or only by
 * hand, plus exception dates. [today] anchors a new repetition.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleSection(schedule: RoutineSchedule, today: LocalDate, onChange: (RoutineSchedule) -> Unit) {
    FieldLabel(stringResource(Res.string.schedule_title) + ": " + scheduleText(schedule))
    val anchor = schedule.anchor ?: today
    val kinds = ScheduleKind.entries.map { stringResource(it.label()) }
    SegmentedPills(
        options = kinds,
        selected = schedule.kind.ordinal,
        onSelected = { onChange(schedule.switchedTo(ScheduleKind.entries[it], anchor)) },
        modifier = Modifier.fillMaxWidth(),
        stretch = true,
    )
    when (schedule.kind) {
        ScheduleKind.WEEKLY -> {
            FieldLabel(stringResource(Res.string.editor_days))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                DayOfWeek.entries.forEach { day ->
                    val selected = day in schedule.days
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = selected,
                        // The last day stays: no days means "only by hand", which has its own chip.
                        onClick = {
                            val next = if (selected) schedule.days - day else schedule.days + day
                            if (next.isNotEmpty()) onChange(schedule.copy(days = next))
                        },
                        label = { Text(day.shortLabel()) },
                    )
                }
            }
            Stepper(
                text =
                    if (schedule.interval == 1) {
                        stringResource(Res.string.schedule_every_week)
                    } else {
                        stringResource(Res.string.schedule_every_weeks, schedule.interval)
                    },
                value = schedule.interval,
                range = 1..RoutineSchedule.MAX_WEEKS,
                onChange = { onChange(schedule.copy(interval = it, anchor = anchor)) },
            )
            if (schedule.interval > 1) AnchorRow(anchor, today) { onChange(schedule.copy(anchor = it)) }
        }

        ScheduleKind.DAILY -> {
            Stepper(
                text = stringResource(Res.string.schedule_every_days, schedule.interval),
                value = schedule.interval,
                range = 1..RoutineSchedule.MAX_DAYS,
                onChange = { onChange(schedule.copy(interval = it)) },
            )
            AnchorRow(anchor, today) { onChange(schedule.copy(anchor = it)) }
        }

        ScheduleKind.MANUAL -> {}
    }
    if (schedule.isScheduled) ExceptionsRow(schedule, today, onChange)
}

internal fun ScheduleKind.label() =
    when (this) {
        ScheduleKind.WEEKLY -> Res.string.schedule_weekly
        ScheduleKind.DAILY -> Res.string.schedule_daily
        ScheduleKind.MANUAL -> Res.string.schedule_manual
    }

private fun RoutineSchedule.switchedTo(kind: ScheduleKind, anchor: LocalDate): RoutineSchedule =
    when (kind) {
        ScheduleKind.WEEKLY -> {
            copy(unit = RepeatUnit.WEEK, interval = 1, days = days.ifEmpty { setOf(anchor.dayOfWeek) }, anchor = anchor)
        }

        ScheduleKind.DAILY -> {
            copy(unit = RepeatUnit.DAY, interval = 2, anchor = anchor)
        }

        ScheduleKind.MANUAL -> {
            copy(unit = RepeatUnit.WEEK, interval = 1, days = emptySet())
        }
    }

@Composable
private fun AnchorRow(anchor: LocalDate, today: LocalDate, onChange: (LocalDate) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.schedule_from, shortDateLabel(anchor, today)),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { picking = true }) { Text(stringResource(Res.string.schedule_from_pick)) }
    }
    if (picking) {
        DatePickDialog(anchor, onDismiss = { picking = false }) {
            picking = false
            onChange(it)
        }
    }
}
