package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.presentation.TimeGrid
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_priorities
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp

private val PRIORITY_PANE_WIDTH = 420.dp

/** Daily Planner (spec §7): the day as a timeline next to the ranked tasks, with the reasons for each choice. */
@Composable
fun PlannerScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRun: (String) -> Unit = {},
    onOpenRoutines: () -> Unit = {},
) {
    val viewModel = koinViewModel<PlannerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editingAvailability by remember { mutableStateOf(false) }
    var showPriorities by rememberSaveable { mutableStateOf(false) }
    val openItem: (CalendarItem) -> Unit = { item ->
        when (val ref = item.ref) {
            is ItemRef.Task -> onOpenTask(ref.id)
            is ItemRef.Routine -> onOpenRoutines()
            else -> onOpenCalendar()
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            PageHeader(title = title)
            val current = state
            if (current != null) {
                val proposeNow by viewModel.shouldProposeMorningPlan.collectAsStateWithLifecycle()
                if (proposeNow) {
                    MorningProposalCard(
                        blocks = current.plan.blocks.size,
                        duration = durationText(current.plan.plannedMinutes),
                        onApply = viewModel::applyMorningProposal,
                        onDismiss = viewModel::dismissMorningProposal,
                    )
                }
                DayBar(current, viewModel::goToday, { viewModel.shiftDay(-1) }, { viewModel.shiftDay(1) })
                ProfileRow(current.profile, viewModel::setProfile, onEditAvailability = { editingAvailability = true })
                SituationRow(current.situation, viewModel::setSituation)
                Summary(
                    current,
                    onApply = viewModel::apply,
                    onApplyReplanning = viewModel::applyReplanning,
                    onDismissReplanning = viewModel::dismissReplanning,
                    onSelectRoutineVariant = viewModel::selectRoutineVariant,
                    onStartRoutine = { routineId, variant ->
                        viewModel.startRoutine(routineId, variant, onOpenRun)
                    },
                    onResumeRun = onOpenRun,
                    onOpenRoutines = onOpenRoutines,
                )
                if (!twoPanes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FilterChip(
                            selected = !showPriorities,
                            onClick = { showPriorities = false },
                            label = { Text(stringResource(Res.string.planner_tab_plan)) },
                        )
                        FilterChip(
                            selected = showPriorities,
                            onClick = { showPriorities = true },
                            label = { Text(stringResource(Res.string.planner_tab_priorities)) },
                        )
                    }
                }
                val timeline: @Composable (Modifier) -> Unit = { paneModifier ->
                    TimeGrid(
                        days = listOf(current.day),
                        items = current.timeline,
                        today = current.today,
                        now = current.now,
                        onItemClick = openItem,
                        onSlotClick = {},
                        onDayClick = {},
                        modifier = paneModifier,
                        onItemMove = viewModel::moveItem,
                    )
                }
                val priorities: @Composable (Modifier) -> Unit = { paneModifier ->
                    PriorityList(current, onOpenTask, viewModel::toggleExcluded, paneModifier)
                }
                if (twoPanes) {
                    Row(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
                        timeline(Modifier.weight(1f).fillMaxHeight())
                        priorities(
                            Modifier
                                .width(
                                    PRIORITY_PANE_WIDTH,
                                ).fillMaxHeight()
                                .padding(start = AppTheme.spacing.cardGap),
                        )
                    }
                } else if (showPriorities) {
                    priorities(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
                } else {
                    timeline(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
                }
                if (editingAvailability) {
                    AvailabilityDialog(
                        profile = current.profile,
                        initial = current.availability,
                        onDismiss = { editingAvailability = false },
                        onSave = {
                            editingAvailability = false
                            viewModel.saveAvailability(current.profile, it)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayBar(state: PlannerUiState, onToday: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = onPrev) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        Text(
            state.day.longLabel(state.today),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}
