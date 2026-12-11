package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Proposal
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.event_reason
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One goal: progress, explained risk with proposals, forecast, trend, milestones, links and history. */
@Composable
fun GoalDetail(
    goalId: String,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenGoal: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<GoalDetailViewModel>(key = "goal-$goalId") { parametersOf(goalId) }
    val loaded by viewModel.status.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val options by viewModel.linkOptions.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val isOverride by viewModel.isOverride.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var dialog by remember { mutableStateOf<DetailDialog?>(null) }
    var showingHistory by remember { mutableStateOf(false) }
    val status = loaded ?: return
    val goal = status.goal
    val today = viewModel.today
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Header(goal, onClose, onEdit, onAction = { state ->
            if (state == GoalState.ABANDONED || state == GoalState.ARCHIVED) {
                dialog = DetailDialog.StateReason(state)
            } else {
                viewModel.setState(state)
            }
        }, onCustomize = { dialog = DetailDialog.Customize }, onDelete = { dialog = DetailDialog.Delete }, onHistory = {
            showingHistory =
                true
        })
        if (showingHistory) GoalHistoryDialog(goal, history, today) { showingHistory = false }
        Text(goal.title, style = MaterialTheme.typography.headlineSmall)
        Hint(
            listOf(
                stringResource(goal.kind.label()),
                stringResource(goal.period.label()),
                windowLabel(status.window, goal.period, today),
            ).joinToString(" · "),
        )
        if (!goal.state.isOpen && goal.stateReason.isNotBlank()) {
            Hint(stringResource(Res.string.event_reason, goal.stateReason))
        }
        ProgressCard(status, today, onProposal = { proposal ->
            when (proposal) {
                is Proposal.LowerTarget -> dialog = DetailDialog.Lower(proposal.to)
                is Proposal.MoveDeadline -> dialog = DetailDialog.Move(proposal.to)
                Proposal.MarkCompleted -> viewModel.setState(GoalState.COMPLETED)
                Proposal.AddLinks -> dialog = DetailDialog.AddLink
                is Proposal.KeepPace -> Unit
            }
        })
        LogButtons(goal, today, viewModel)
        dashboard.visibleFor(goal.kind).forEach { widget ->
            GoalWidgetSection(widget, status, links, viewModel, onOpenGoal, onDialog = { dialog = it })
        }
        Spacer(Modifier.height(48.dp))
    }

    dialog?.let { open ->
        // A new milestone is a page of its own, laid over the goal; the rest are small questions.
        val page: @Composable () -> Unit = {
            GoalDetailDialog(open, status, links, options, dashboard, isOverride, viewModel, onClose) { dialog = null }
        }
        if (open == DetailDialog.AddMilestone) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { page() }
        } else {
            page()
        }
    }
}
