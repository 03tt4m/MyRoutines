package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineCondition
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineTriggerProfiles
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.ok
import it.matteopinna.myroutines.feature.routines.resources.trigger_add
import it.matteopinna.myroutines.feature.routines.resources.trigger_add_condition
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode_all
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode_any
import it.matteopinna.myroutines.feature.routines.resources.trigger_no_routine
import it.matteopinna.myroutines.feature.routines.resources.trigger_none
import it.matteopinna.myroutines.feature.routines.resources.trigger_remove_condition
import it.matteopinna.myroutines.feature.routines.resources.trigger_title
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_calendar
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_energy
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_place
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_profile
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_routine
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_time
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * Editor of a routine trigger (spec §4 Scheduling/triggers, ADR 0011): a mode (ALL/ANY) and a list of
 * conditions. The template stores the trigger; the Planner reads it to decide when the routine is due.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TriggerSection(
    trigger: RoutineTrigger,
    others: List<Routine>,
    onChange: (RoutineTrigger) -> Unit,
) {
    FieldLabel(stringResource(Res.string.trigger_title))
    if (trigger.isEmpty) {
        Text(
            stringResource(Res.string.trigger_none),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { onChange(RoutineTrigger(conditions = listOf(defaultCondition(others)))) }) {
            Text(stringResource(Res.string.trigger_add))
        }
        return
    }

    FieldLabel(stringResource(Res.string.trigger_mode))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TriggerMode.entries.forEach { mode ->
            FilterChip(
                selected = mode == trigger.mode,
                onClick = { onChange(trigger.copy(mode = mode)) },
                label = { Text(stringResource(mode.label())) },
            )
        }
    }

    trigger.conditions.forEachIndexed { index, condition ->
        ConditionRow(
            condition = condition,
            others = others,
            onChange = { updated ->
                onChange(trigger.copy(conditions = trigger.conditions.toMutableList().apply { set(index, updated) }))
            },
            onRemove = {
                onChange(trigger.copy(conditions = trigger.conditions.filterIndexed { i, _ -> i != index }))
            },
        )
    }

    OutlinedButton(onClick = { onChange(trigger.copy(conditions = trigger.conditions + defaultCondition(others))) }) {
        Text(stringResource(Res.string.trigger_add_condition))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionRow(
    condition: RoutineCondition,
    others: List<Routine>,
    onChange: (RoutineCondition) -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                ConditionType.entries.forEach { type ->
                    FilterChip(
                        selected = type == condition.type(),
                        onClick = { onChange(type.default(others)) },
                        label = { Text(stringResource(type.label())) },
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.trigger_remove_condition))
            }
        }
        when (condition) {
            is RoutineCondition.ProfileIs -> {
                ProfileChips(condition.profiles) { onChange(condition.copy(profiles = it)) }
            }

            is RoutineCondition.EnergyIs -> {
                EnergyChips(condition.energy) { onChange(condition.copy(energy = it)) }
            }

            is RoutineCondition.RoutineCompleted -> {
                RoutinePicker(condition.routineId, others) { onChange(condition.copy(routineId = it)) }
            }

            is RoutineCondition.AfterTime -> {
                TimeButton(condition.time) { onChange(condition.copy(time = it)) }
            }

            is RoutineCondition.PlaceIs -> {
                PlaceChips(condition.places) { onChange(condition.copy(places = it)) }
            }

            is RoutineCondition.CalendarEventOn -> {
                DateButton(condition.day) { onChange(condition.copy(day = it)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileChips(selected: Set<String>, onToggle: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoutineTriggerProfiles.ALL.forEach { name ->
            FilterChip(
                selected = name in selected,
                onClick = { onToggle(if (name in selected) selected - name else selected + name) },
                label = { Text(stringResource(name.profileLabel() ?: Res.string.trigger_type_profile)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnergyChips(selected: Energy, onSelect: (Energy) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Energy.entries.forEach { energy ->
            FilterChip(
                selected = energy == selected,
                onClick = { onSelect(energy) },
                label = { Text(stringResource(energy.label())) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinePicker(selectedId: String, others: List<Routine>, onSelect: (String) -> Unit) {
    if (others.isEmpty()) {
        Text(
            stringResource(Res.string.trigger_no_routine),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        others.forEach { routine ->
            FilterChip(
                selected = routine.id == selectedId,
                onClick = { onSelect(routine.id) },
                label = { Text(routine.title) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceChips(selected: Set<String>, onToggle: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkContext.entries.forEach { place ->
            FilterChip(
                selected = place.name in selected,
                onClick = { onToggle(if (place.name in selected) selected - place.name else selected + place.name) },
                label = { Text(place.name) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateButton(day: LocalDate, onChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { picking = true }) { Text(day.toString()) }
    if (picking) {
        val state =
            rememberDatePickerState(
                initialSelectedDateMillis = day.atTime(0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds(),
            )
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picking = false
                        state.selectedDateMillis?.let { millis ->
                            onChange(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                        }
                    },
                ) {
                    Text(stringResource(Res.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(Res.string.cancel)) }
            },
            text = { DatePicker(state = state) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeButton(time: LocalTime, onChange: (LocalTime) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { picking = true }) { Text(time.text()) }
    if (picking) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picking = false
                        onChange(LocalTime(state.hour, state.minute))
                    },
                ) { Text(stringResource(Res.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(Res.string.cancel)) } },
            text = { TimePicker(state = state) },
        )
    }
}

private enum class ConditionType {
    PROFILE,
    ENERGY,
    ROUTINE,
    TIME,
    PLACE,
    CALENDAR,
    ;

    fun default(others: List<Routine>): RoutineCondition =
        when (this) {
            PROFILE -> RoutineCondition.ProfileIs(setOf("RECOVERY"))
            ENERGY -> RoutineCondition.EnergyIs(Energy.LOW)
            ROUTINE -> RoutineCondition.RoutineCompleted(others.firstOrNull()?.id.orEmpty())
            TIME -> RoutineCondition.AfterTime(LocalTime(9, 0))
            PLACE -> RoutineCondition.PlaceIs(setOf("HOME"))
            CALENDAR -> RoutineCondition.CalendarEventOn(LocalDate(2026, 1, 1))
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

private fun RoutineCondition.type(): ConditionType =
    when (this) {
        is RoutineCondition.ProfileIs -> ConditionType.PROFILE
        is RoutineCondition.EnergyIs -> ConditionType.ENERGY
        is RoutineCondition.RoutineCompleted -> ConditionType.ROUTINE
        is RoutineCondition.AfterTime -> ConditionType.TIME
        is RoutineCondition.PlaceIs -> ConditionType.PLACE
        is RoutineCondition.CalendarEventOn -> ConditionType.CALENDAR
    }

private fun TriggerMode.label(): StringResource =
    when (this) {
        TriggerMode.ALL -> Res.string.trigger_mode_all
        TriggerMode.ANY -> Res.string.trigger_mode_any
    }

private fun defaultCondition(others: List<Routine>): RoutineCondition = ConditionType.PROFILE.default(others)
