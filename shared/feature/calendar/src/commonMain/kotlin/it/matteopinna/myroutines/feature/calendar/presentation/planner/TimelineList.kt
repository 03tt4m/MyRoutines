package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope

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
