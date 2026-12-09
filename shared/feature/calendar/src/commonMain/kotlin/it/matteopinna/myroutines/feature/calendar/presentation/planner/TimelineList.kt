package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_all_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_block_slot
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_default
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_row
import it.matteopinna.myroutines.feature.calendar.resources.planner_fixed
import it.matteopinna.myroutines.feature.calendar.resources.planner_free_gap
import it.matteopinna.myroutines.feature.calendar.resources.planner_insert
import it.matteopinna.myroutines.feature.calendar.resources.planner_now
import it.matteopinna.myroutines.feature.calendar.resources.planner_rename
import it.matteopinna.myroutines.feature.calendar.resources.planner_suggested
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60

/** The day as a list in order of time, with the gaps to fill and the kept-free times (the Planner's timeline). */
@Composable
internal fun PlannerTimelineList(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    modifier: Modifier = Modifier,
) {
    val availability = current.availability
    val rows =
        remember(current) {
            timelineRows(
                day = current.day,
                items = current.timeline,
                blocked = current.blocked,
                names = current.blockedNames,
                from = availability.start.hour * MINUTES_PER_HOUR + availability.start.minute,
                until = availability.end.hour * MINUTES_PER_HOUR + availability.end.minute,
                nowMinute =
                    if (current.day ==
                        current.today
                    ) {
                        current.now.hour * MINUTES_PER_HOUR + current.now.minute
                    } else {
                        null
                    },
            )
        }
    var renaming by remember { mutableStateOf<IntRange?>(null) }
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        itemsIndexed(rows, key = { index, row -> "$index-${row.start}-${row::class.simpleName}" }) { _, row ->
            when (row) {
                is TimelineRow.AllDay -> {
                    AllDayRow(row.item, actions)
                }

                is TimelineRow.Entry -> {
                    EntryRow(row, current, actions)
                }

                is TimelineRow.Blocked -> {
                    BlockedRow(row, current.canPlan, onInsert = { actions.tapSlot(row.range.first) }) {
                        renaming = row.range
                    }
                }

                is TimelineRow.Free -> {
                    FreeRow(row, current.canPlan, actions) {
                        viewModel.saveBlockedHours(current.blocked + listOf(row.start..row.end), BlockedScope.THIS_DAY)
                    }
                }

                is TimelineRow.Now -> {
                    NowRow(row.start)
                }
            }
        }
    }
    renaming?.let { range ->
        BandNameDialog(current.blockedNames[range].orEmpty(), onDismiss = { renaming = null }) { name ->
            viewModel.saveBlockedHours(
                current.blocked,
                BlockedScope.THIS_DAY,
                current.blockedNames + (range to name),
            )
            renaming = null
        }
    }
}

@Composable
private fun RowCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun AllDayRow(item: CalendarItem, actions: PlannerActions) {
    RowCard(Modifier.clickable(role = Role.Button) { actions.openItem(item) }) {
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(Res.string.planner_all_day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EntryRow(row: TimelineRow.Entry, current: PlannerUiState, actions: PlannerActions) {
    val item = row.item
    val past = current.day < current.today || (current.day == current.today && row.end <= nowMinute(current))
    val tag =
        when {
            item.proposed -> Res.string.planner_suggested
            item.ref is ItemRef.Event || item.ref is ItemRef.Google -> Res.string.planner_fixed
            else -> null
        }
    RowCard(Modifier.clickable(role = Role.Button) { actions.openItem(item) }) {
        Text(
            timeText(row.start.toTime()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                listOfNotNull(
                    "${timeText(row.start.toTime())}–${timeText(row.end.toTime())}",
                    tag?.let { stringResource(it) },
                    item.location.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BlockedRow(row: TimelineRow.Blocked, canPlan: Boolean, onInsert: () -> Unit, onRename: () -> Unit) {
    RowCard {
        Column(Modifier.weight(1f)) {
            Text(
                row.name.ifBlank { stringResource(Res.string.planner_blocked_default) },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(
                    Res.string.planner_blocked_row,
                    timeText(row.range.first.toTime()),
                    timeText(row.range.last.toTime()),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onRename) { Text(stringResource(Res.string.planner_rename)) }
        if (canPlan) TextButton(onClick = onInsert) { Text(stringResource(Res.string.planner_insert)) }
    }
}

@Composable
private fun FreeRow(row: TimelineRow.Free, canPlan: Boolean, actions: PlannerActions, onBlock: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = AppTheme.spacing.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(
                Res.string.planner_free_gap,
                timeText(row.start.toTime()),
                timeText(row.end.toTime()),
                durationText(row.end - row.start),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (canPlan) {
            TextButton(onClick = { actions.tapSlot(row.start) }) { Text(stringResource(Res.string.planner_insert)) }
            OutlinedButton(onClick = onBlock) { Text(stringResource(Res.string.planner_block_slot)) }
        }
    }
}

@Composable
private fun NowRow(minute: Int) {
    Text(
        stringResource(Res.string.planner_now, timeText(minute.toTime())),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = AppTheme.spacing.item),
    )
}

private fun nowMinute(current: PlannerUiState): Int = current.now.hour * MINUTES_PER_HOUR + current.now.minute
