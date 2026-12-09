package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.PageHeader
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp

private val SIDE_PANE_WIDTH = 400.dp

/** Weekly planning (spec §7): each day's load against its free time, and the tasks still without a day. */
@Composable
fun WeekPlanScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<WeekPlanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var showUnplanned by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            PageHeader(title = title)
            val current = state
            if (current != null) {
                WeekBar(current, viewModel)
                ProposalBar(current, viewModel)
                if (!twoPanes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = !showUnplanned,
                            onClick = { showUnplanned = false },
                            label = { Text(stringResource(Res.string.week_tab_days)) },
                        )
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = showUnplanned,
                            onClick = { showUnplanned = true },
                            label = {
                                Text(
                                    "${stringResource(Res.string.week_tab_unplanned)} (${current.unplanned.size})",
                                )
                            },
                        )
                    }
                }
                val contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                if (twoPanes) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = contentPadding) {
                            days(current, viewModel, onOpenTask)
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
                            days(current, viewModel, onOpenTask)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
        Text(
            periodLabel(CalendarView.WEEK, state.weekStart, state.weekEnd, state.weekStart),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}

@Composable
private fun ProposalBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        when {
            !state.canPlan -> {
                Text(stringResource(Res.string.week_past), style = MaterialTheme.typography.bodyMedium)
            }

            state.hasProposal -> {
                val count = state.days.sumOf { day -> day.tasks.count { it.proposed } }
                Text(stringResource(Res.string.week_proposal, count), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    Button(onClick = viewModel::applyProposal) { Text(stringResource(Res.string.week_apply)) }
                    OutlinedButton(
                        onClick = viewModel::discardProposal,
                    ) { Text(stringResource(Res.string.week_discard)) }
                }
            }

            else -> {
                Button(onClick = viewModel::propose, enabled = state.unplanned.isNotEmpty()) {
                    Text(stringResource(Res.string.week_propose))
                }
            }
        }
    }
}

internal fun LazyListScope.days(state: WeekPlanUiState, viewModel: WeekPlanViewModel, onOpenTask: (String) -> Unit) {
    items(state.days, key = { it.day.toString() }) { day ->
        DayCard(state, day, viewModel, onOpenTask)
    }
    item(key = "week-note-${state.weekStart}") { WeekNote(state.saved, viewModel::close) }
}
