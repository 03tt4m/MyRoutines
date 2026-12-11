package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode_all
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode_any
import it.matteopinna.myroutines.feature.routines.resources.trigger_no_routine
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_calendar
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_energy
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_place
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_profile
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_routine
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_time
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_START_HOUR = 9
private const val SAMPLE_YEAR = 2026

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutinePicker(selectedId: String, others: List<Routine>, onSelect: (String) -> Unit) {
    if (others.isEmpty()) {
        Text(
            stringResource(Res.string.trigger_no_routine),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        others.forEach { routine ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = routine.id == selectedId,
                onClick = { onSelect(routine.id) },
                label = { Text(routine.title) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaceChips(selected: Set<String>, onToggle: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        WorkContext.entries.forEach { place ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = place.name in selected,
                onClick = { onToggle(if (place.name in selected) selected - place.name else selected + place.name) },
                label = { Text(place.name) },
            )
        }
    }
}

@Composable
internal fun DateButton(day: LocalDate, onChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { picking = true }) { Text(day.toString()) }
    if (picking) {
        DatePickDialog(
            initial = day,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}

@Composable
internal fun TimeButton(time: LocalTime, onChange: (LocalTime) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { picking = true }) { Text(time.text()) }
    if (picking) {
        TimePickDialog(
            title = "",
            initial = time,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}

internal enum class ConditionType {
    PROFILE,
    ENERGY,
    ROUTINE,
    TIME,
    PLACE,
    CALENDAR,
    ;

    fun default(others: List<Routine>): RuleCondition =
        when (this) {
            PROFILE -> RuleCondition.ProfileIs(setOf("RECOVERY"))
            ENERGY -> RuleCondition.EnergyIs(Energy.LOW)
            ROUTINE -> RuleCondition.Completed(others.firstOrNull()?.id.orEmpty())
            TIME -> RuleCondition.AfterTime(LocalTime(DEFAULT_START_HOUR, 0))
            PLACE -> RuleCondition.PlaceIs(setOf("HOME"))
            CALENDAR -> RuleCondition.CalendarEventOn(LocalDate(SAMPLE_YEAR, 1, 1))
        }

    fun label(): StringResource =
        when (this) {
            PROFILE -> Res.string.trigger_type_profile
            ENERGY -> Res.string.trigger_type_energy
            ROUTINE -> Res.string.trigger_type_routine
            TIME -> Res.string.trigger_type_time
            PLACE -> Res.string.trigger_type_place
            CALENDAR -> Res.string.trigger_type_calendar
        }
}

/** The editor type of a condition; null for task-only conditions, which triggers never hold. */
internal fun RuleCondition.type(): ConditionType? =
    when (this) {
        is RuleCondition.ProfileIs -> ConditionType.PROFILE
        is RuleCondition.EnergyIs -> ConditionType.ENERGY
        is RuleCondition.Completed -> ConditionType.ROUTINE
        is RuleCondition.AfterTime -> ConditionType.TIME
        is RuleCondition.PlaceIs -> ConditionType.PLACE
        is RuleCondition.CalendarEventOn -> ConditionType.CALENDAR
        is RuleCondition.StateIs, is RuleCondition.FieldIs, is RuleCondition.IsClosed -> null
    }

internal fun TriggerMode.label(): StringResource =
    when (this) {
        TriggerMode.ALL -> Res.string.trigger_mode_all
        TriggerMode.ANY -> Res.string.trigger_mode_any
    }

internal fun defaultCondition(others: List<Routine>): RuleCondition = ConditionType.ENERGY.default(others)
