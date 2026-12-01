package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.countdown_minutes
import it.matteopinna.myroutines.feature.timer.resources.discard
import it.matteopinna.myroutines.feature.timer.resources.end_series
import it.matteopinna.myroutines.feature.timer.resources.focus_open
import it.matteopinna.myroutines.feature.timer.resources.interruption_notifications
import it.matteopinna.myroutines.feature.timer.resources.interruption_other
import it.matteopinna.myroutines.feature.timer.resources.interruption_people
import it.matteopinna.myroutines.feature.timer.resources.interruption_personal
import it.matteopinna.myroutines.feature.timer.resources.interruption_phone
import it.matteopinna.myroutines.feature.timer.resources.interruption_question
import it.matteopinna.myroutines.feature.timer.resources.interruptions_count
import it.matteopinna.myroutines.feature.timer.resources.kind_break
import it.matteopinna.myroutines.feature.timer.resources.kind_long_break
import it.matteopinna.myroutines.feature.timer.resources.less_time
import it.matteopinna.myroutines.feature.timer.resources.link_task
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.more_time
import it.matteopinna.myroutines.feature.timer.resources.next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.no_task
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_cycle
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_summary
import it.matteopinna.myroutines.feature.timer.resources.preset_edit
import it.matteopinna.myroutines.feature.timer.resources.preset_new
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.skip_break
import it.matteopinna.myroutines.feature.timer.resources.start
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.start_next_pomodoro
import it.matteopinna.myroutines.feature.timer.resources.stop
import it.matteopinna.myroutines.feature.timer.resources.what_are_you_doing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private val QUICK_MINUTES = listOf(5, 10, 15, 25, 45, 60)
private const val STEP_MINUTES = 5

@Composable
internal fun TimerCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
internal fun kindLabel(session: TimerSession): String =
    when (session.kind) {
        TimerKind.STOPWATCH -> {
            stringResource(Res.string.mode_stopwatch)
        }

        TimerKind.COUNTDOWN -> {
            stringResource(Res.string.mode_countdown)
        }

        TimerKind.POMODORO_WORK -> {
            stringResource(
                Res.string.pomodoro_cycle,
                session.pomodoro.cycleInSet(session.cycle ?: 1),
                session.pomodoro.cyclesBeforeLongBreak,
            )
        }

        TimerKind.POMODORO_BREAK -> {
            stringResource(Res.string.kind_break)
        }

        TimerKind.POMODORO_LONG_BREAK -> {
            stringResource(Res.string.kind_long_break)
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveTimerCard(
    session: TimerSession,
    now: Instant,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onStartBreak: () -> Unit,
    onDiscard: () -> Unit,
    onInterruption: (InterruptionCategory) -> Unit,
    onFocus: (() -> Unit)?,
) {
    val elapsed = session.elapsedAt(now)
    val remaining = session.remainingAt(now)
    val overtime = remaining != null && remaining.isNegative()
    val clock =
        when {
            remaining == null -> clockText(elapsed)
            overtime -> "+" + clockText(-remaining)
            else -> clockText(remaining, roundUp = true)
        }
    val target = session.target

    TimerCard {
        Text(
            kindLabel(session),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (session.title.isNotBlank()) {
            Text(
                session.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            clock,
            style = MaterialTheme.typography.displayLarge,
            color = if (overtime) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
        )
        if (target != null && target.isPositive()) {
            LinearProgressIndicator(
                progress = { (elapsed / target).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val status =
            when {
                session.isPaused -> stringResource(Res.string.paused)
                overtime -> stringResource(Res.string.overtime)
                else -> null
            }
        if (status != null) {
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (session.isPaused) {
            InterruptionPicker(selected = session.openInterruption?.category, onSelected = onInterruption)
        } else if (session.interruptions.isNotEmpty()) {
            Text(
                pluralStringResource(
                    Res.plurals.interruptions_count,
                    session.interruptions.size,
                    session.interruptions.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            when (session.kind) {
                TimerKind.POMODORO_WORK -> {
                    Button(onClick = onStartBreak) { Text(stringResource(Res.string.start_break)) }
                }

                TimerKind.POMODORO_BREAK, TimerKind.POMODORO_LONG_BREAK -> {
                    Button(onClick = onFinish) { Text(stringResource(Res.string.skip_break)) }
                }

                TimerKind.STOPWATCH, TimerKind.COUNTDOWN -> {}
            }
            if (session.isPaused) {
                IconLabelButton(Icons.Rounded.PlayArrow, Res.string.resume, onResume)
            } else {
                IconLabelButton(TimerIcons.Pause, Res.string.pause, onPause)
            }
            if (!session.kind.isBreak) {
                OutlinedButton(onClick = onFinish) {
                    Icon(TimerIcons.Stop, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Text(
                        stringResource(Res.string.stop),
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
            if (onFocus != null) {
                Button(
                    onClick = onFocus,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                ) {
                    Text(
                        text = stringResource(Res.string.focus_open),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            TextButton(onClick = onDiscard) { Text(stringResource(Res.string.discard)) }
        }
    }
}

@Composable
private fun IconLabelButton(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(label), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
internal fun NextPomodoroCard(
    next: NextPomodoro,
    cycle: Int,
    pomodoro: PomodoroSettings,
    onStart: () -> Unit,
    onEndSeries: () -> Unit,
) {
    TimerCard {
        Text(
            stringResource(Res.string.next_pomodoro, pomodoro.cycleInSet(cycle), pomodoro.cyclesBeforeLongBreak),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (next.title.isNotBlank()) Text(next.title, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = onStart) { Text(stringResource(Res.string.start_next_pomodoro)) }
            TextButton(onClick = onEndSeries) { Text(stringResource(Res.string.end_series)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupCard(
    setup: TimerSetup,
    tasks: List<TaskOption>,
    presets: List<TimerPreset>,
    preset: TimerPreset?,
    onPresetSelected: (TimerPreset) -> Unit,
    onEditPreset: (TimerPreset?) -> Unit,
    onModeSelected: (TimerMode) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onTitleChange: (String) -> Unit,
    onTaskSelected: (TaskOption?) -> Unit,
    onStart: () -> Unit,
) {
    TimerCard {
        val modes =
            listOf(
                TimerMode.POMODORO to Res.string.mode_pomodoro,
                TimerMode.STOPWATCH to Res.string.mode_stopwatch,
                TimerMode.COUNTDOWN to Res.string.mode_countdown,
            )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = setup.mode == mode,
                    onClick = { onModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                ) { Text(stringResource(label), maxLines = 1) }
            }
        }

        when (setup.mode) {
            TimerMode.POMODORO -> {
                PresetPicker(presets, preset, onPresetSelected, onEditPreset)
                val pomodoro = (preset ?: TimerPreset.BUILT_IN.first()).settings
                Text(
                    stringResource(
                        Res.string.pomodoro_summary,
                        pomodoro.work.inWholeMinutes.toInt(),
                        pomodoro.shortBreak.inWholeMinutes.toInt(),
                        pomodoro.cyclesBeforeLongBreak,
                        pomodoro.longBreak.inWholeMinutes.toInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TimerMode.COUNTDOWN -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val lessTime = stringResource(Res.string.less_time)
                    FilledTonalIconButton(
                        onClick = { onMinutesChange(setup.countdownMinutes - STEP_MINUTES) },
                        modifier = Modifier.semantics { contentDescription = lessTime },
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        stringResource(Res.string.countdown_minutes, setup.countdownMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    FilledTonalIconButton(onClick = { onMinutesChange(setup.countdownMinutes + STEP_MINUTES) }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.more_time))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    QUICK_MINUTES.forEach { minutes ->
                        FilterChip(
                            selected = setup.countdownMinutes == minutes,
                            onClick = { onMinutesChange(minutes) },
                            label = { Text(stringResource(Res.string.countdown_minutes, minutes)) },
                        )
                    }
                }
            }

            TimerMode.STOPWATCH -> {}
        }

        OutlinedTextField(
            value = setup.title,
            onValueChange = onTitleChange,
            label = { Text(stringResource(Res.string.what_are_you_doing)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TaskSelector(selected = setup.task, tasks = tasks, onSelected = onTaskSelected)

        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.start), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}

@Composable
internal fun TaskSelector(
    selected: TaskOption?,
    tasks: List<TaskOption>,
    onSelected: (TaskOption?) -> Unit,
    selectedFallback: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                selected?.title ?: selectedFallback ?: stringResource(Res.string.link_task),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.no_task)) },
                onClick = {
                    expanded = false
                    onSelected(null)
                },
            )
            tasks.forEach { task ->
                DropdownMenuItem(
                    text = {
                        Text(
                            task.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = if (task.isSubtask) 16.dp else 0.dp),
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(task)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPicker(
    presets: List<TimerPreset>,
    selected: TimerPreset?,
    onSelected: (TimerPreset) -> Unit,
    onEdit: (TimerPreset?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        presets.forEach { preset ->
            FilterChip(
                selected = preset.id == selected?.id,
                onClick = { onSelected(preset) },
                label = { Text(preset.name) },
            )
        }
        if (selected != null) {
            TextButton(onClick = { onEdit(selected) }) { Text(stringResource(Res.string.preset_edit)) }
        }
        TextButton(onClick = { onEdit(null) }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.preset_new), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InterruptionPicker(selected: InterruptionCategory?, onSelected: (InterruptionCategory) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(
            stringResource(Res.string.interruption_question),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            InterruptionCategory.entries.forEach { category ->
                FilterChip(
                    selected = category == selected,
                    onClick = { onSelected(category) },
                    label = { Text(stringResource(category.label())) },
                )
            }
        }
    }
}

internal fun InterruptionCategory.label(): StringResource =
    when (this) {
        InterruptionCategory.PEOPLE -> Res.string.interruption_people
        InterruptionCategory.PHONE -> Res.string.interruption_phone
        InterruptionCategory.NOTIFICATIONS -> Res.string.interruption_notifications
        InterruptionCategory.PERSONAL -> Res.string.interruption_personal
        InterruptionCategory.OTHER -> Res.string.interruption_other
    }
