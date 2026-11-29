package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.empty_routines
import it.matteopinna.myroutines.feature.routines.resources.new_routine
import it.matteopinna.myroutines.feature.routines.resources.resume_run
import it.matteopinna.myroutines.feature.routines.resources.skip_today
import it.matteopinna.myroutines.feature.routines.resources.start
import it.matteopinna.myroutines.feature.routines.resources.start_variant
import it.matteopinna.myroutines.feature.routines.resources.streak_best
import it.matteopinna.myroutines.feature.routines.resources.streak_current
import it.matteopinna.myroutines.feature.routines.resources.streak_this_week
import it.matteopinna.myroutines.feature.routines.resources.streak_week
import it.matteopinna.myroutines.feature.routines.resources.streak_weeks
import it.matteopinna.myroutines.feature.routines.resources.today_abandoned
import it.matteopinna.myroutines.feature.routines.resources.today_completed
import it.matteopinna.myroutines.feature.routines.resources.today_in_progress
import it.matteopinna.myroutines.feature.routines.resources.today_partial
import it.matteopinna.myroutines.feature.routines.resources.today_planned
import it.matteopinna.myroutines.feature.routines.resources.today_skipped
import it.matteopinna.myroutines.feature.routines.resources.usual_minutes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoutineList(
    title: String,
    state: RoutinesUiState?,
    selectedId: String?,
    onNew: () -> Unit,
    onOpen: (Routine) -> Unit,
    onStart: (Routine, Variant) -> Unit,
    onResume: (RoutineRun) -> Unit,
    onSkip: (Routine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    LazyColumn(
        modifier = modifier.padding(horizontal = spacing.pageHorizontal),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        item {
            PageHeader(title = title) {
                FilledTonalButton(onClick = onNew) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(stringResource(Res.string.new_routine), Modifier.padding(start = ButtonDefaults.IconSpacing))
                }
            }
        }
        val items = state?.items.orEmpty()
        if (state != null && items.isEmpty()) {
            item { EmptyState(stringResource(Res.string.empty_routines), Modifier.padding(top = 48.dp)) }
        }
        items(items, key = { it.routine.id }) { item ->
            RoutineCard(
                item = item,
                selected = item.routine.id == selectedId,
                onOpen = { onOpen(item.routine) },
                onStart = { onStart(item.routine, it) },
                onResume = onResume,
                onSkip = { onSkip(item.routine) },
            )
        }
        item { Spacer(Modifier.height(96.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutineCard(
    item: RoutineItem,
    selected: Boolean,
    onOpen: () -> Unit,
    onStart: (Variant) -> Unit,
    onResume: (RoutineRun) -> Unit,
    onSkip: () -> Unit,
    showStreak: Boolean = true,
) {
    val routine = item.routine
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(colors.surfaceContainerLow)
                .then(if (selected) Modifier.border(2.dp, colors.primary, MaterialTheme.shapes.medium) else Modifier)
                .clickable(onClick = onOpen)
                .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Text(
            routine.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta =
            buildList {
                add(stringResource(routine.kind.label()))
                add(scheduleText(routine.schedule))
                routine.preferredTime?.let { add(it.text()) }
                routine.minutesFor(routine.defaultVariant)?.let { add(minutesText(it)) }
                item.usualMinutes?.let { add(stringResource(Res.string.usual_minutes, minutesText(it))) }
            }
        Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        val status = statusText(item)
        if (status != null) {
            Text(status, style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }
        val weeklyTarget = routine.streakRules.weeklyTarget
        if (showStreak && (routine.schedule.isScheduled || weeklyTarget != null)) {
            val streak = item.streak
            Text(
                buildList {
                    if (routine.schedule.isScheduled) {
                        add(stringResource(Res.string.streak_current, streak.current))
                        add(stringResource(Res.string.streak_best, streak.best))
                    }
                    if (weeklyTarget != null) {
                        add(stringResource(Res.string.streak_this_week, streak.thisWeek, weeklyTarget))
                        add(stringResource(Res.string.streak_weeks, streak.weeksInARow))
                    } else {
                        add(stringResource(Res.string.streak_week, streak.lastWeek))
                    }
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        ) {
            val active = item.active
            if (active != null) {
                Button(onClick = { onResume(active) }) { Text(stringResource(Res.string.resume_run)) }
            } else if (routine.steps.any { !it.isPhase }) {
                StartButton(routine, onStart)
                if (item.plannedToday && item.todayState == null) {
                    TextButton(onClick = onSkip) { Text(stringResource(Res.string.skip_today)) }
                }
            }
        }
    }
}

@Composable
private fun StartButton(routine: Routine, onStart: (Variant) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    Button(onClick = { onStart(routine.defaultVariant) }) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(Res.string.start), Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
    Box {
        TextButton(onClick = { choosing = true }) {
            Text(stringResource(Res.string.start_variant))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
            Variant.entries.forEach { variant ->
                val minutes = routine.minutesFor(variant)
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(variant.label()) + (minutes?.let { " · ${minutesText(it)}" } ?: ""),
                        )
                    },
                    onClick = {
                        choosing = false
                        onStart(variant)
                    },
                )
            }
        }
    }
}

@Composable
private fun statusText(item: RoutineItem): String? =
    when {
        item.active != null -> {
            stringResource(
                Res.string.today_in_progress,
                item.active.doneCount,
                item.active.stepCount,
            )
        }

        item.todayState == RunState.COMPLETED -> {
            stringResource(Res.string.today_completed)
        }

        item.todayState == RunState.PARTIAL -> {
            stringResource(Res.string.today_partial)
        }

        item.todayState == RunState.SKIPPED -> {
            stringResource(Res.string.today_skipped)
        }

        item.todayState == RunState.ABANDONED -> {
            stringResource(Res.string.today_abandoned)
        }

        item.plannedToday -> {
            stringResource(Res.string.today_planned)
        }

        else -> {
            null
        }
    }
