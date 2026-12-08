package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_abandon
import it.matteopinna.myroutines.feature.goals.resources.action_archive
import org.jetbrains.compose.resources.stringResource

/** The dialog the goal page is showing. */
@Composable
internal fun GoalDetailDialog(
    open: DetailDialog,
    status: GoalStatus,
    links: List<GoalLink>,
    options: List<LinkOption>,
    dashboard: GoalDashboard,
    isOverride: Boolean,
    viewModel: GoalDetailViewModel,
    onClose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val goal = status.goal
    val today = viewModel.today
    when (open) {
        is DetailDialog.StateReason -> {
            StateReasonDetail(open.state, viewModel, onDismiss)
        }

        is DetailDialog.Lower -> {
            ProposalDialog(
                lower = formatAmount(goal.kind, goal.unit, open.to),
                onDismiss = onDismiss,
                onConfirm = { reason ->
                    onDismiss()
                    viewModel.lowerTarget(open.to, reason)
                },
            )
        }

        is DetailDialog.Move -> {
            ProposalDialog(
                move = dateLabel(open.to, today),
                onDismiss = onDismiss,
                onConfirm = { reason ->
                    onDismiss()
                    viewModel.moveDeadline(open.to, reason)
                },
            )
        }

        DetailDialog.Delete -> {
            DeleteDialog(onDismiss = onDismiss, onConfirm = {
                onDismiss()
                viewModel.delete(onClose)
            })
        }

        DetailDialog.AddLink -> {
            AddLinkDetail(links, options, viewModel, onDismiss)
        }

        DetailDialog.AddMilestone -> {
            MilestoneDialog(
                goal = goal,
                today = today,
                onDismiss = onDismiss,
                others = status.milestones.map { it.milestone },
                onConfirm = { title, threshold, due, after ->
                    onDismiss()
                    viewModel.addMilestone(title, threshold, due, after)
                },
            )
        }

        DetailDialog.Customize -> {
            CustomizeDetail(dashboard, goal.kind, isOverride, viewModel, onDismiss)
        }

        DetailDialog.AddEntry -> {
            EntryDialog(
                goal = goal,
                today = today,
                onDismiss = onDismiss,
                onConfirm = { day, amount, note -> if (viewModel.addEntry(day, amount, note)) onDismiss() },
            )
        }
    }
}

@Composable
private fun StateReasonDetail(state: GoalState, viewModel: GoalDetailViewModel, onDismiss: () -> Unit) {
    val title = if (state == GoalState.ABANDONED) Res.string.action_abandon else Res.string.action_archive
    ReasonDialog(
        title = stringResource(title),
        onDismiss = onDismiss,
        onConfirm = { reason ->
            onDismiss()
            viewModel.setState(state, reason)
        },
    )
}

/** Offers only what is not linked yet. */
@Composable
private fun AddLinkDetail(
    links: List<GoalLink>,
    options: List<LinkOption>,
    viewModel: GoalDetailViewModel,
    onDismiss: () -> Unit,
) {
    LinkDialog(
        onNewTag = { name ->
            viewModel.linkNewTag(name)
            onDismiss()
        },
        options = options.filter { option -> links.none { it.type == option.type && it.targetId == option.id } },
        onDismiss = onDismiss,
        onPick = { option ->
            onDismiss()
            viewModel.addLink(option.type, option.id)
        },
        onKeyword = { word ->
            onDismiss()
            viewModel.addLink(LinkType.KEYWORD, word)
        },
    )
}

@Composable
private fun CustomizeDetail(
    dashboard: GoalDashboard,
    kind: GoalKind,
    isOverride: Boolean,
    viewModel: GoalDetailViewModel,
    onDismiss: () -> Unit,
) {
    DashboardDialog(
        dashboard = dashboard,
        kind = kind,
        isOverride = isOverride,
        onChange = viewModel::setDashboard,
        onApplyToAll = { viewModel.applyDashboardToAll(dashboard) },
        onReset = viewModel::resetDashboard,
        onDismiss = onDismiss,
    )
}
