package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.TaskCheckBox
import it.matteopinna.myroutines.feature.calendar.presentation.checkTaskId
import it.matteopinna.myroutines.feature.calendar.presentation.isStruck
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
internal fun AllDayRow(item: CalendarItem, actions: PlannerActions) {
    RowCard(Modifier.clickable(role = Role.Button) { actions.openItem(item) }) {
        TaskCheckBox(item.checkTaskId, item.done, Modifier.padding(end = AppTheme.spacing.item), touch = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (item.isStruck()) TextDecoration.LineThrough else null,
            )
            Text(
                stringResource(Res.string.planner_all_day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun EntryRow(row: TimelineRow.Entry, current: PlannerUiState, actions: PlannerActions) {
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
        TaskCheckBox(item.checkTaskId, item.done, Modifier.padding(end = AppTheme.spacing.item), touch = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                textDecoration = if (item.isStruck()) TextDecoration.LineThrough else null,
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
internal fun BlockedRow(row: TimelineRow.Blocked, canPlan: Boolean, onInsert: () -> Unit, onRename: () -> Unit) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FreeRow(row: TimelineRow.Free, canPlan: Boolean, actions: PlannerActions, onBlock: () -> Unit) {
    // On a phone the buttons go under the text instead of squeezing it into three lines.
    FlowRow(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = AppTheme.spacing.item),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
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
        )
        if (canPlan) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { actions.tapSlot(row.start) }) { Text(stringResource(Res.string.planner_insert)) }
                OutlinedButton(onClick = onBlock) { Text(stringResource(Res.string.planner_block_slot)) }
            }
        }
    }
}

@Composable
internal fun NowRow(minute: Int) {
    Text(
        stringResource(Res.string.planner_now, timeText(minute.toTime())),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = AppTheme.spacing.item),
    )
}

private fun nowMinute(current: PlannerUiState): Int = current.now.hour * MINUTES_PER_HOUR + current.now.minute
