package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.add_phase
import it.matteopinna.myroutines.feature.routines.resources.add_step
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_text
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_title
import it.matteopinna.myroutines.feature.routines.resources.editor_days
import it.matteopinna.myroutines.feature.routines.resources.editor_default_variant
import it.matteopinna.myroutines.feature.routines.resources.editor_kind
import it.matteopinna.myroutines.feature.routines.resources.editor_new_step
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.editor_steps
import it.matteopinna.myroutines.feature.routines.resources.editor_steps_hint
import it.matteopinna.myroutines.feature.routines.resources.editor_time
import it.matteopinna.myroutines.feature.routines.resources.editor_time_none
import it.matteopinna.myroutines.feature.routines.resources.editor_title
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.ok
import it.matteopinna.myroutines.feature.routines.resources.phase
import it.matteopinna.myroutines.feature.routines.resources.save
import it.matteopinna.myroutines.feature.routines.resources.step_minutes_none
import it.matteopinna.myroutines.feature.routines.resources.step_optional
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val MINUTES_STEP = 5

/** Template editor (spec §4). [routineId] blank creates a new routine. */
@Composable
internal fun RoutineEditor(
    routineId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val viewModel =
        koinViewModel<RoutineEditorViewModel>(key = "routine-editor-$routineId") { parametersOf(routineId) }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var confirmDelete by remember { mutableStateOf(false) }
    val routine = draft ?: return
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Spacer(Modifier.weight(1f))
            if (!viewModel.isNew) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.save)) }
        }
        OutlinedTextField(
            value = routine.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        EditorCard {
            KindSelector(routine.kind) { kind -> viewModel.update { it.copy(kind = kind) } }
            DaysSelector(routine.days) { days -> viewModel.update { it.copy(days = days) } }
            TimeRow(routine.preferredTime) { time -> viewModel.update { it.copy(preferredTime = time) } }
            VariantSelector(routine) { variant -> viewModel.update { it.copy(defaultVariant = variant) } }
        }
        val reminders by viewModel.reminders.collectAsStateWithLifecycle()
        EditorCard {
            RemindersField(
                type = ReminderTargetType.ROUTINE,
                reminders = reminders,
                anchors = if (routine.days.isEmpty()) emptyList() else listOf(ReminderAnchor.START),
                timed = { routine.preferredTime != null },
                onChange = viewModel::setReminders,
            )
        }
        SectionHeader(stringResource(Res.string.editor_steps))
        Text(
            stringResource(Res.string.editor_steps_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        routine.steps.forEachIndexed { index, step ->
            StepEditor(
                step = step,
                canMoveUp = index > 0,
                canMoveDown = index < routine.steps.lastIndex,
                onChange = viewModel::updateStep,
                onMove = { viewModel.moveStep(step, it) },
                onRemove = { viewModel.removeStep(step) },
            )
        }
        NewStepRow(onAdd = viewModel::addStep)
        OutlinedTextField(
            value = routine.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(48.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.delete_routine_title)) },
            text = { Text(stringResource(Res.string.delete_routine_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onClose)
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                ) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

@Composable
private fun EditorCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindSelector(kind: RoutineKind, onSelected: (RoutineKind) -> Unit) {
    FieldLabel(stringResource(Res.string.editor_kind))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoutineKind.entries.forEach { entry ->
            FilterChip(
                selected = entry == kind,
                onClick = { onSelected(entry) },
                label = { Text(stringResource(entry.label())) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaysSelector(days: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit) {
    FieldLabel(stringResource(Res.string.editor_days) + ": " + daysText(days))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayOfWeek.entries.forEach { day ->
            FilterChip(
                selected = day in days,
                onClick = { onChange(if (day in days) days - day else days + day) },
                label = { Text(day.shortLabel()) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRow(time: LocalTime?, onChange: (LocalTime?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.editor_time),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { picking = true }) {
            Text(time?.text() ?: stringResource(Res.string.editor_time_none))
        }
        if (time != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.editor_time_none))
            }
        }
    }
    if (picking) {
        val state =
            rememberTimePickerState(initialHour = time?.hour ?: 7, initialMinute = time?.minute ?: 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    onChange(LocalTime(state.hour, state.minute))
                }) { Text(stringResource(Res.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(Res.string.cancel)) } },
            text = { TimePicker(state = state) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariantSelector(routine: Routine, onSelected: (Variant) -> Unit) {
    FieldLabel(stringResource(Res.string.editor_default_variant))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Variant.entries.forEach { variant ->
            val minutes = routine.minutesFor(variant)
            FilterChip(
                selected = variant == routine.defaultVariant,
                onClick = { onSelected(variant) },
                label = { Text(stringResource(variant.label()) + (minutes?.let { " · ${minutesText(it)}" } ?: "")) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepEditor(
    step: RoutineStep,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onChange: (RoutineStep) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (step.isPhase) colors.secondaryContainer else colors.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val phaseLabel: (@Composable () -> Unit)? =
            if (step.isPhase) {
                { Text(stringResource(Res.string.phase)) }
            } else {
                null
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = step.title,
                onValueChange = { onChange(step.copy(title = it)) },
                label = phaseLabel,
                textStyle =
                    if (step.isPhase) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.move_up))
            }
            IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.move_down))
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (!step.isPhase) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = step.requirement == Requirement.OPTIONAL,
                    onClick = {
                        val next =
                            if (step.requirement ==
                                Requirement.OPTIONAL
                            ) {
                                Requirement.MANDATORY
                            } else {
                                Requirement.OPTIONAL
                            }
                        onChange(step.copy(requirement = next))
                    },
                    label = { Text(stringResource(Res.string.step_optional)) },
                )
                MinutesStepper(step.minutes) { onChange(step.copy(minutes = it)) }
                Variant.entries.forEach { variant ->
                    FilterChip(
                        selected = variant in step.variants,
                        onClick = {
                            val variants =
                                if (variant in
                                    step.variants
                                ) {
                                    step.variants - variant
                                } else {
                                    step.variants + variant
                                }
                            onChange(step.copy(variants = variants))
                        },
                        label = { Text(stringResource(variant.label())) },
                    )
                }
            }
        }
    }
}

/** Minutes move in steps of 5 (1 below 5); "nessuna stima" below the minimum. */
@Composable
private fun MinutesStepper(minutes: Int?, onChange: (Int?) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = {
            onChange(
                when {
                    minutes == null -> null
                    minutes <= 1 -> null
                    minutes <= MINUTES_STEP -> minutes - 1
                    else -> minutes - MINUTES_STEP
                },
            )
        }) { Text("−") }
        Text(
            minutes?.let(::minutesText) ?: stringResource(Res.string.step_minutes_none),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = {
            onChange(
                when {
                    minutes == null -> 1
                    minutes < MINUTES_STEP -> minutes + 1
                    else -> (minutes + MINUTES_STEP).coerceAtMost(Routine.MAX_STEP_MINUTES)
                },
            )
        }) { Text("+") }
    }
}

@Composable
private fun NewStepRow(onAdd: (String, Boolean) -> Unit) {
    var text by remember { mutableStateOf("") }
    val add = { phase: Boolean ->
        onAdd(text, phase)
        text = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(stringResource(Res.string.editor_new_step)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add(false) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { add(false) }, enabled = text.isNotBlank()) { Text(stringResource(Res.string.add_step)) }
            OutlinedButton(
                onClick = { add(true) },
                enabled = text.isNotBlank(),
            ) { Text(stringResource(Res.string.add_phase)) }
        }
    }
}
