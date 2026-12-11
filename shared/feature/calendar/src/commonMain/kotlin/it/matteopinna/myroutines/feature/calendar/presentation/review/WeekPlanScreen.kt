package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarView
import it.matteopinna.myroutines.feature.calendar.presentation.periodLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.label
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.week_apply
import it.matteopinna.myroutines.feature.calendar.resources.week_discard
import it.matteopinna.myroutines.feature.calendar.resources.week_next
import it.matteopinna.myroutines.feature.calendar.resources.week_past
import it.matteopinna.myroutines.feature.calendar.resources.week_previous
import it.matteopinna.myroutines.feature.calendar.resources.week_proposal
import it.matteopinna.myroutines.feature.calendar.resources.week_propose
import it.matteopinna.myroutines.feature.calendar.resources.week_tab_days
import it.matteopinna.myroutines.feature.calendar.resources.week_tab_unplanned
import it.matteopinna.myroutines.feature.calendar.resources.week_this
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp

private val SIDE_PANE_WIDTH = 400.dp

/** Weekly planning (spec §7): each day's load against its free time, and the tasks still without a day. */
@Composable
fun WeekPlanScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenPlanner: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<WeekPlanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var showUnplanned by rememberSaveable { mutableStateOf(false) }
    var keeping by remember { mutableStateOf<LocalDate?>(null) }
    val actions = DayActions(openPlanner = onOpenPlanner, keepFree = { keeping = it })
    keeping?.let { day -> DayKeptDialog(day, viewModel) { keeping = null } }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            val current = state
            PageHeader(title = title) {
                if (current != null && current.canPlan && !current.hasProposal) {
                    Button(onClick = viewModel::propose, enabled = current.unplanned.isNotEmpty()) {
                        Text(stringResource(Res.string.week_propose))
                    }
                }
            }
            if (current != null) {
                WeekBar(current, viewModel)
                ProposalBar(current, viewModel)
                if (!twoPanes) {
                    SegmentedPills(
                        options =
                            listOf(
                                stringResource(Res.string.week_tab_days),
                                "${stringResource(Res.string.week_tab_unplanned)} (${current.unplanned.size})",
                            ),
                        selected = if (showUnplanned) 1 else 0,
                        onSelected = { showUnplanned = it == 1 },
                    )
                }
                val contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                if (twoPanes) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = contentPadding) {
                            days(current, viewModel, onOpenTask, actions)
                        }
                        LazyColumn(
                            Modifier.width(SIDE_PANE_WIDTH).fillMaxHeight().padding(start = AppTheme.spacing.cardGap),
                            contentPadding = contentPadding,
                        ) {
                            unplanned(current, viewModel, onOpenTask)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = contentPadding) {
                        if (showUnplanned) {
                            unplanned(
                                current,
                                viewModel,
                                onOpenTask,
                            )
                        } else {
                            days(current, viewModel, onOpenTask, actions)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    // The dates go under the buttons when there is no room beside them, rather than being cut.
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = viewModel::goThisWeek) { Text(stringResource(Res.string.week_this)) }
            IconButton(onClick = { viewModel.shiftWeek(-1) }) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(Res.string.week_previous),
                )
            }
            IconButton(onClick = { viewModel.shiftWeek(1) }) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(Res.string.week_next),
                )
            }
        }
        Text(
            periodLabel(CalendarView.WEEK, state.weekStart, state.weekEnd, state.weekStart),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.CenterVertically).padding(start = 8.dp),
        )
    }
}

internal fun LazyListScope.days(
    state: WeekPlanUiState,
    viewModel: WeekPlanViewModel,
    onOpenTask: (String) -> Unit,
    actions: DayActions,
) {
    items(state.days, key = { it.day.toString() }) { day ->
        DayCard(state, day, viewModel, onOpenTask, actions)
    }
    item(key = "week-note-${state.weekStart}") { WeekNote(state.saved, viewModel::close) }
}
