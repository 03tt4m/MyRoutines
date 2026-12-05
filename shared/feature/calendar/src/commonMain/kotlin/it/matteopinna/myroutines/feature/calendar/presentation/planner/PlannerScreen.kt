package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp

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
                PlannerDayControls(
                    current = current,
                    viewModel = viewModel,
                    onEditAvailability = { editingAvailability = true },
                    onOpenRun = onOpenRun,
                    onOpenRoutines = onOpenRoutines,
                )
                PlannerPanes(
                    current = current,
                    viewModel = viewModel,
                    twoPanes = twoPanes,
                    showPriorities = showPriorities,
                    onShowPriorities = { showPriorities = it },
                    onItemClick = openItem,
                    onOpenTask = onOpenTask,
                )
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
