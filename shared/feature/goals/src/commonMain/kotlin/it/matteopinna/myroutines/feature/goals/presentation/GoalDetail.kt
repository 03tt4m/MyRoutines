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
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.domain.Proposal
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_abandon
import it.matteopinna.myroutines.feature.goals.resources.action_archive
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
        }, onCustomize = { dialog = DetailDialog.Customize }, onDelete = { dialog = DetailDialog.Delete })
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
        dashboard.visibleFor(goal.kind).forEach { widget ->
            when (widget) {
                GoalWidget.SUBGOALS -> {
                    SubgoalsSection(status, today, onOpenGoal)
                }

                GoalWidget.FORECAST -> {
                    ForecastSection(status, today)
                }

                GoalWidget.TREND -> {
                    TrendSection(status)
                }

                GoalWidget.PERIODS -> {
                    PeriodsSection(status, today)
                }

                GoalWidget.MILESTONES -> {
                    MilestonesSection(
                        status = status,
                        today = today,
                        onAdd = { dialog = DetailDialog.AddMilestone },
                        onToggle = { viewModel.toggleMilestone(it.milestone) },
                        onDelete = { viewModel.deleteMilestone(it.milestone) },
                    )
                }

                GoalWidget.LINKS -> {
                    LinksSection(links, onAdd = { dialog = DetailDialog.AddLink }, onRemove = viewModel::removeLink)
                }

                GoalWidget.ENTRIES -> {
                    EntriesSection(
                        status,
                        today,
                        onAdd = { dialog = DetailDialog.AddEntry },
                        onDelete = viewModel::deleteEntry,
                    )
                }

                GoalWidget.EVENTS -> {
                    EventsSection(goal, history, today)
                }

                GoalWidget.NOTES -> {
                    NotesSection(goal)
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    when (val open = dialog) {
        null -> {
            Unit
        }

        is DetailDialog.StateReason -> {
            ReasonDialog(
                title =
                    stringResource(
                        if (open.state == GoalState.ABANDONED) Res.string.action_abandon else Res.string.action_archive,
                    ),
                onDismiss = { dialog = null },
                onConfirm = { reason ->
                    dialog = null
                    viewModel.setState(open.state, reason)
                },
            )
        }

        is DetailDialog.Lower -> {
            ProposalDialog(
                lower = formatAmount(goal.kind, goal.unit, open.to),
                onDismiss = { dialog = null },
                onConfirm = { reason ->
                    dialog = null
                    viewModel.lowerTarget(open.to, reason)
                },
            )
        }

        is DetailDialog.Move -> {
            ProposalDialog(
                move = dateLabel(open.to, today),
                onDismiss = { dialog = null },
                onConfirm = { reason ->
                    dialog = null
                    viewModel.moveDeadline(open.to, reason)
                },
            )
        }

        DetailDialog.Delete -> {
            DeleteDialog(onDismiss = { dialog = null }, onConfirm = {
                dialog = null
                viewModel.delete(onClose)
            })
        }

        DetailDialog.AddLink -> {
            LinkDialog(
                options =
                    options.filter { option ->
                        links.none { it.type == option.type && it.targetId == option.id }
                    },
                onDismiss = { dialog = null },
                onPick = { option ->
                    dialog = null
                    viewModel.addLink(option.type, option.id)
                },
            )
        }

        DetailDialog.AddMilestone -> {
            MilestoneDialog(
                goal = goal,
                today = today,
                onDismiss = { dialog = null },
                onConfirm = { title, threshold, due ->
                    dialog = null
                    viewModel.addMilestone(title, threshold, due)
                },
            )
        }

        DetailDialog.Customize -> {
            DashboardDialog(
                dashboard = dashboard,
                kind = goal.kind,
                isOverride = isOverride,
                onChange = viewModel::setDashboard,
                onApplyToAll = { viewModel.applyDashboardToAll(dashboard) },
                onReset = viewModel::resetDashboard,
                onDismiss = { dialog = null },
            )
        }

        DetailDialog.AddEntry -> {
            EntryDialog(
                goal = goal,
                today = today,
                onDismiss = { dialog = null },
                onConfirm = { day, amount, note -> if (viewModel.addEntry(day, amount, note)) dialog = null },
            )
        }
    }
}
