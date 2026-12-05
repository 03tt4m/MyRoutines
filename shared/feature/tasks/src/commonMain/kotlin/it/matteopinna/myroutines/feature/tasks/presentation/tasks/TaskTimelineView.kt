package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskTimeline
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.timeline_after
import it.matteopinna.myroutines.feature.tasks.resources.timeline_before
import it.matteopinna.myroutines.feature.tasks.resources.timeline_empty
import it.matteopinna.myroutines.feature.tasks.resources.timeline_outside
import it.matteopinna.myroutines.feature.tasks.resources.timeline_undated
import org.jetbrains.compose.resources.stringResource

private val MIN_DAY_WIDTH = 72.dp

private const val MIN_DAYS = 7

private const val MAX_DAYS = 14

/**
 * Timeline layout (spec §3 Views): the days across, one lane per group, each open task with a date as a
 * bar from its planned day to its due day. Tasks outside the window or without a date are only counted.
 */
@Composable
internal fun TaskTimelineView(
    state: TasksUiState,
    selectedId: String?,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    val timeline = state.timeline ?: return
    val spacing = AppTheme.spacing
    val laneDrag = remember { TimelineLaneDrag() }
    BoxWithConstraints(modifier) {
        val usable = maxWidth - spacing.pageHorizontal * 2
        val days = (usable / MIN_DAY_WIDTH).toInt().coerceIn(MIN_DAYS, MAX_DAYS)
        LaunchedEffect(days) { actions.onDays(days) }
        val dayWidth = usable / timeline.window.days
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = spacing.pageHorizontal,
                    end = spacing.pageHorizontal,
                    bottom = 96.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
        ) {
            item(key = "nav") { WindowNav(timeline.window, state.today, actions) }
            item(key = "days") { DayHeader(timeline.window, state.today, dayWidth) }
            if (timeline.isEmpty) {
                item(key = "empty") { EmptyState(stringResource(Res.string.timeline_empty)) }
            }
            timeline.lanes.forEach { lane ->
                item(key = "lane-${lane.key}") {
                    val regionId = "header-${lane.key}"
                    val hovered = laneDrag.active && laneDrag.hovered == lane.key
                    DisposableEffect(regionId) { onDispose { laneDrag.unregister(regionId) } }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { laneDrag.register(regionId, lane.key, it.boundsInRoot()) }
                            .then(
                                if (hovered) {
                                    Modifier
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        SectionHeader(
                            text = groupTitle(lane.key, state.projectNames, state.customFieldChoices),
                            color = groupColor(lane.key),
                        )
                    }
                }
                items(lane.bars, key = { it.task.id }) { bar ->
                    BarRow(
                        bar,
                        timeline.window,
                        state.today,
                        dayWidth,
                        bar.task.id == selectedId,
                        lane.key,
                        state.moveTargetsOf(bar.task),
                        laneDrag,
                        onOpen = { actions.onOpen(bar.task.id) },
                        onMoveDates = { days -> actions.onMoveDates(bar.task, days) },
                        onMove = { target -> actions.onMove(bar.task, target) },
                    )
                }
            }
            item(key = "outside") { OutsideNote(timeline) }
        }
    }
}

@Composable
private fun OutsideNote(timeline: TaskTimeline) {
    val before = stringResource(Res.string.timeline_before, timeline.before)
    val after = stringResource(Res.string.timeline_after, timeline.after)
    val undated = stringResource(Res.string.timeline_undated, timeline.undated)
    val parts =
        buildList {
            if (timeline.before > 0) add(before)
            if (timeline.after > 0) add(after)
            if (timeline.undated > 0) add(undated)
        }
    if (parts.isEmpty()) return
    Text(
        text = "${stringResource(Res.string.timeline_outside)}: ${parts.joinToString(" · ")}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}
