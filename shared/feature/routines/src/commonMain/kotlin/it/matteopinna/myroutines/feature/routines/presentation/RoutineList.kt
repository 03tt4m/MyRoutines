package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.empty_routines
import it.matteopinna.myroutines.feature.routines.resources.link_changed
import it.matteopinna.myroutines.feature.routines.resources.new_routine
import it.matteopinna.myroutines.feature.routines.resources.open_history
import it.matteopinna.myroutines.feature.routines.resources.quick_done
import it.matteopinna.myroutines.feature.routines.resources.resume_run
import it.matteopinna.myroutines.feature.routines.resources.skip_today
import it.matteopinna.myroutines.feature.routines.resources.start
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
    onTick: (Routine, Boolean) -> Unit,
    onHistory: (Routine) -> Unit,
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
                onTick = { onTick(item.routine, it) },
                onHistory = { onHistory(item.routine) },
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
    onTick: (Boolean) -> Unit,
    onHistory: (() -> Unit)? = null,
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
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onOpen)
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
        if (item.sourceChanged) {
            Text(
                stringResource(Res.string.link_changed),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
        }
        if (showStreak) StreakLine(item)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        ) {
            val active = item.active
            if (active != null) {
                Button(onClick = { onResume(active) }) { Text(stringResource(Res.string.resume_run)) }
            } else if (routine.steps.any { !it.isPhase }) {
                if (routine.isQuick) {
                    QuickTick(item.todayState == RunState.COMPLETED, onTick)
                } else {
                    StartButton(routine, onStart)
                }
                if (item.plannedToday && item.todayState == null) {
                    TextButton(onClick = onSkip) { Text(stringResource(Res.string.skip_today)) }
                }
            }
            if (onHistory != null) {
                TextButton(onClick = onHistory) { Text(stringResource(Res.string.open_history)) }
            }
        }
    }
}

/** The one tick of a quick routine. */
@Composable
private fun QuickTick(done: Boolean, onTick: (Boolean) -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).toggleable(value = done, role = Role.Checkbox, onValueChange = onTick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = done, onCheckedChange = null, modifier = Modifier.padding(end = 8.dp))
        Text(stringResource(Res.string.quick_done), style = MaterialTheme.typography.labelLarge)
    }
}
