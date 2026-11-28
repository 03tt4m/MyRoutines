package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.goals.domain.Proposal
import it.matteopinna.myroutines.feature.goals.domain.RiskReason
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_abandon
import it.matteopinna.myroutines.feature.goals.resources.action_archive
import it.matteopinna.myroutines.feature.goals.resources.action_complete
import it.matteopinna.myroutines.feature.goals.resources.action_customize
import it.matteopinna.myroutines.feature.goals.resources.action_delete
import it.matteopinna.myroutines.feature.goals.resources.action_edit
import it.matteopinna.myroutines.feature.goals.resources.action_more
import it.matteopinna.myroutines.feature.goals.resources.action_pause
import it.matteopinna.myroutines.feature.goals.resources.action_reactivate
import it.matteopinna.myroutines.feature.goals.resources.action_resume
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.entry_add
import it.matteopinna.myroutines.feature.goals.resources.event_abandoned
import it.matteopinna.myroutines.feature.goals.resources.event_archived
import it.matteopinna.myroutines.feature.goals.resources.event_completed
import it.matteopinna.myroutines.feature.goals.resources.event_paused
import it.matteopinna.myroutines.feature.goals.resources.event_reactivated
import it.matteopinna.myroutines.feature.goals.resources.event_reason
import it.matteopinna.myroutines.feature.goals.resources.event_rescheduled
import it.matteopinna.myroutines.feature.goals.resources.event_resized
import it.matteopinna.myroutines.feature.goals.resources.event_resumed
import it.matteopinna.myroutines.feature.goals.resources.events_empty
import it.matteopinna.myroutines.feature.goals.resources.forecast_confidence
import it.matteopinna.myroutines.feature.goals.resources.forecast_days
import it.matteopinna.myroutines.feature.goals.resources.forecast_days_open
import it.matteopinna.myroutines.feature.goals.resources.forecast_expected
import it.matteopinna.myroutines.feature.goals.resources.forecast_inactive
import it.matteopinna.myroutines.feature.goals.resources.forecast_needed
import it.matteopinna.myroutines.feature.goals.resources.forecast_never
import it.matteopinna.myroutines.feature.goals.resources.forecast_pace
import it.matteopinna.myroutines.feature.goals.resources.forecast_projected
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_original
import it.matteopinna.myroutines.feature.goals.resources.level_target
import it.matteopinna.myroutines.feature.goals.resources.link_add
import it.matteopinna.myroutines.feature.goals.resources.link_deleted
import it.matteopinna.myroutines.feature.goals.resources.link_remove
import it.matteopinna.myroutines.feature.goals.resources.links_empty
import it.matteopinna.myroutines.feature.goals.resources.milestone_at
import it.matteopinna.myroutines.feature.goals.resources.milestone_due_on
import it.matteopinna.myroutines.feature.goals.resources.milestone_new
import it.matteopinna.myroutines.feature.goals.resources.milestone_overdue
import it.matteopinna.myroutines.feature.goals.resources.milestone_reached
import it.matteopinna.myroutines.feature.goals.resources.milestone_reached_on
import it.matteopinna.myroutines.feature.goals.resources.milestones_empty
import it.matteopinna.myroutines.feature.goals.resources.milestones_manual_only
import it.matteopinna.myroutines.feature.goals.resources.no_deadline
import it.matteopinna.myroutines.feature.goals.resources.outcome_measured
import it.matteopinna.myroutines.feature.goals.resources.outcome_no_measure
import it.matteopinna.myroutines.feature.goals.resources.outcome_range
import it.matteopinna.myroutines.feature.goals.resources.proposal_complete
import it.matteopinna.myroutines.feature.goals.resources.proposal_keep_pace
import it.matteopinna.myroutines.feature.goals.resources.proposal_link
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower
import it.matteopinna.myroutines.feature.goals.resources.proposal_move
import it.matteopinna.myroutines.feature.goals.resources.reason_hit_rate
import it.matteopinna.myroutines.feature.goals.resources.reason_idle
import it.matteopinna.myroutines.feature.goals.resources.reason_no_subgoals
import it.matteopinna.myroutines.feature.goals.resources.reason_nothing_linked
import it.matteopinna.myroutines.feature.goals.resources.reason_overdue
import it.matteopinna.myroutines.feature.goals.resources.reason_pace_gap
import it.matteopinna.myroutines.feature.goals.resources.reason_projection
import it.matteopinna.myroutines.feature.goals.resources.reason_reached
import it.matteopinna.myroutines.feature.goals.resources.reason_streak_broken
import it.matteopinna.myroutines.feature.goals.resources.reason_subgoals_behind
import it.matteopinna.myroutines.feature.goals.resources.section_entries
import it.matteopinna.myroutines.feature.goals.resources.section_events
import it.matteopinna.myroutines.feature.goals.resources.section_forecast
import it.matteopinna.myroutines.feature.goals.resources.section_history
import it.matteopinna.myroutines.feature.goals.resources.section_links
import it.matteopinna.myroutines.feature.goals.resources.section_milestones
import it.matteopinna.myroutines.feature.goals.resources.section_notes
import it.matteopinna.myroutines.feature.goals.resources.section_subgoals
import it.matteopinna.myroutines.feature.goals.resources.section_trend
import it.matteopinna.myroutines.feature.goals.resources.subgoals_empty
import it.matteopinna.myroutines.feature.goals.resources.trend_days
import it.matteopinna.myroutines.feature.goals.resources.trend_empty
import it.matteopinna.myroutines.feature.goals.resources.value_of
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val ENTRIES_SHOWN = 20

/** Dialogs the detail can open; one at a time. */
private sealed interface DetailDialog {
    data class StateReason(
        val state: GoalState,
    ) : DetailDialog

    data class Lower(
        val to: Double,
    ) : DetailDialog

    data class Move(
        val to: LocalDate,
    ) : DetailDialog

    data object Delete : DetailDialog

    data object AddLink : DetailDialog

    data object AddMilestone : DetailDialog

    data object AddEntry : DetailDialog

    data object Customize : DetailDialog
}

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

@Composable
private fun Header(
    goal: Goal,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onAction: (GoalState) -> Unit,
    onCustomize: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.action_edit))
        }
        Column {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.action_more))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val actions =
                    when (goal.state) {
                        GoalState.ACTIVE -> {
                            listOf(
                                GoalState.PAUSED to Res.string.action_pause,
                                GoalState.COMPLETED to Res.string.action_complete,
                                GoalState.ABANDONED to Res.string.action_abandon,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.PAUSED -> {
                            listOf(
                                GoalState.ACTIVE to Res.string.action_resume,
                                GoalState.ABANDONED to Res.string.action_abandon,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.COMPLETED, GoalState.ABANDONED -> {
                            listOf(
                                GoalState.ACTIVE to Res.string.action_reactivate,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.ARCHIVED -> {
                            listOf(GoalState.ACTIVE to Res.string.action_reactivate)
                        }
                    }
                actions.forEach { (state, label) ->
                    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                        menu = false
                        onAction(state)
                    })
                }
                DropdownMenuItem(text = { Text(stringResource(Res.string.action_customize)) }, onClick = {
                    menu = false
                    onCustomize()
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.action_delete)) }, onClick = {
                    menu = false
                    onDelete()
                })
            }
        }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressCard(status: GoalStatus, today: LocalDate, onProposal: (Proposal) -> Unit) {
    val goal = status.goal
    val color = status.risk.level.color()
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(
                    Res.string.value_of,
                    formatAmount(goal.kind, goal.unit, status.value),
                    formatAmount(goal.kind, goal.unit, status.levels.target),
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Badge(stringResource(status.badge()), color)
        }
        LevelsBar(status.levels, status.value, color)
        if (goal.kind == GoalKind.OUTCOME) {
            Hint(outcomeText(goal, status.measured))
        } else {
            Hint(levelsText(goal.kind, goal.unit, goal.levels))
        }
        status.reached.label()?.let {
            Text(
                stringResource(it),
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
        }
        if (goal.isResized) {
            Hint(
                stringResource(Res.string.level_original, levelsText(goal.kind, goal.unit, goal.original)),
            )
        }
        status.risk.reasons.forEach { reason ->
            Text(reasonText(reason, goal, today), style = MaterialTheme.typography.bodyMedium)
        }
        val proposals = status.risk.proposals
        proposals.filterIsInstance<Proposal.KeepPace>().forEach {
            Text(
                stringResource(Res.string.proposal_keep_pace, formatRate(goal.kind, goal.unit, it.neededPerDay)),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        val actions = proposals.filter { it !is Proposal.KeepPace }
        if (actions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.forEach { proposal ->
                    val label =
                        when (proposal) {
                            is Proposal.LowerTarget -> {
                                stringResource(
                                    Res.string.proposal_lower,
                                    formatAmount(goal.kind, goal.unit, proposal.to),
                                )
                            }

                            is Proposal.MoveDeadline -> {
                                stringResource(Res.string.proposal_move, dateLabel(proposal.to, today))
                            }

                            Proposal.MarkCompleted -> {
                                stringResource(Res.string.proposal_complete)
                            }

                            Proposal.AddLinks -> {
                                stringResource(Res.string.proposal_link)
                            }

                            is Proposal.KeepPace -> {
                                ""
                            }
                        }
                    OutlinedButton(onClick = { onProposal(proposal) }) { Text(label) }
                }
            }
        }
    }
}

/** "Da 80 kg a 75 kg · ultima misura 77 kg". */
@Composable
private fun outcomeText(goal: Goal, measured: Double?): String {
    val range =
        stringResource(
            Res.string.outcome_range,
            formatAmount(goal.kind, goal.unit, goal.startValue ?: 0.0),
            formatAmount(goal.kind, goal.unit, goal.levels.target),
        )
    val last =
        measured?.let { stringResource(Res.string.outcome_measured, formatAmount(goal.kind, goal.unit, it)) }
            ?: stringResource(Res.string.outcome_no_measure)
    return "$range · $last"
}

/** Subgoals of a compound goal, each opening its own detail. */
@Composable
private fun SubgoalsSection(status: GoalStatus, today: LocalDate, onOpen: (String) -> Unit) {
    SectionHeader(stringResource(Res.string.section_subgoals))
    if (status.subgoals.isEmpty()) {
        Hint(stringResource(Res.string.subgoals_empty))
        return
    }
    status.subgoals.forEach { child -> GoalRow(child, selected = false, today = today) { onOpen(child.goal.id) } }
}

@Composable
private fun levelsText(kind: GoalKind, unit: String, levels: Levels): String =
    listOfNotNull(
        levels.minimum?.let { stringResource(Res.string.level_minimum) + " " + formatAmount(kind, unit, it) },
        stringResource(Res.string.level_target) + " " + formatAmount(kind, unit, levels.target),
        levels.ideal?.let { stringResource(Res.string.level_ideal) + " " + formatAmount(kind, unit, it) },
    ).joinToString(" · ")

@Composable
private fun reasonText(reason: RiskReason, goal: Goal, today: LocalDate): String =
    when (reason) {
        is RiskReason.Projection -> {
            stringResource(
                Res.string.reason_projection,
                formatAmount(goal.kind, goal.unit, reason.projected),
                formatAmount(goal.kind, goal.unit, reason.target),
            )
        }

        is RiskReason.PaceGap -> {
            stringResource(
                Res.string.reason_pace_gap,
                formatRate(goal.kind, goal.unit, reason.currentPerDay),
                formatRate(goal.kind, goal.unit, reason.neededPerDay),
            )
        }

        is RiskReason.Idle -> {
            stringResource(Res.string.reason_idle, reason.days)
        }

        is RiskReason.HitRate -> {
            stringResource(Res.string.reason_hit_rate, reason.hits, reason.periods)
        }

        is RiskReason.Overdue -> {
            stringResource(Res.string.reason_overdue, dateLabel(reason.dueDate, today))
        }

        RiskReason.Reached -> {
            stringResource(Res.string.reason_reached)
        }

        RiskReason.NothingLinked -> {
            stringResource(Res.string.reason_nothing_linked)
        }

        RiskReason.NoSubgoals -> {
            stringResource(Res.string.reason_no_subgoals)
        }

        is RiskReason.SubgoalsBehind -> {
            stringResource(Res.string.reason_subgoals_behind, reason.count)
        }

        is RiskReason.StreakBroken -> {
            stringResource(Res.string.reason_streak_broken, reason.since)
        }
    }

@Composable
private fun ForecastSection(status: GoalStatus, today: LocalDate) {
    val goal = status.goal
    SectionHeader(stringResource(Res.string.section_forecast))
    val forecast = status.forecast
    if (forecast == null) {
        Hint(stringResource(Res.string.forecast_inactive))
        return
    }
    Card {
        val left = forecast.daysLeft
        Hint(
            if (left == null) {
                stringResource(Res.string.forecast_days_open, forecast.elapsedDays)
            } else {
                stringResource(Res.string.forecast_days, forecast.elapsedDays, left)
            },
        )
        InfoRow(stringResource(Res.string.forecast_pace), formatRate(goal.kind, goal.unit, forecast.pacePerDay))
        forecast.projected?.let {
            InfoRow(stringResource(Res.string.forecast_projected), formatAmount(goal.kind, goal.unit, it))
        }
        forecast.neededPerDay?.let {
            InfoRow(
                stringResource(Res.string.forecast_needed),
                formatRate(goal.kind, goal.unit, it),
            )
        }
        if (status.value < status.levels.target && goal.period == GoalPeriod.NONE) {
            val expected = forecast.expectedDate
            if (expected == null) {
                Hint(stringResource(Res.string.forecast_never))
            } else {
                InfoRow(stringResource(Res.string.forecast_expected), dateLabel(expected, today))
            }
        }
        InfoRow(stringResource(Res.string.forecast_confidence), stringResource(forecast.confidence.label()))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TrendSection(status: GoalStatus) {
    if (status.goal.kind == GoalKind.COMPLETION && status.trend.none { it.value > 0 }) return
    SectionHeader(stringResource(Res.string.section_trend))
    Card {
        if (status.trend.none { it.value != 0.0 }) {
            Hint(stringResource(Res.string.trend_empty))
        } else {
            val length = status.window.length
            val dailyTarget =
                length?.let { status.levels.target / it }?.takeIf {
                    status.goal.period !=
                        GoalPeriod.DAY
                }
            TrendChart(status.trend, dailyTarget, labelColorFor(status))
            Hint(stringResource(Res.string.trend_days, status.trend.size))
        }
    }
}

@Composable
private fun labelColorFor(status: GoalStatus) =
    if (status.goal.state.isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

@Composable
private fun PeriodsSection(status: GoalStatus, today: LocalDate) {
    if (status.history.isEmpty()) return
    val goal = status.goal
    SectionHeader(stringResource(Res.string.section_history))
    Card {
        status.history.forEach { period ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val label =
                    if (goal.period == GoalPeriod.DAY) {
                        dateLabel(period.window.start, today)
                    } else {
                        windowLabel(period.window, goal.period, today)
                    }
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    formatAmount(goal.kind, goal.unit, period.value),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
            val semantic = AppTheme.semanticColors
            LevelsBar(
                goal.levels,
                period.value,
                if (period.value >= goal.levels.target) semantic.positive else semantic.neutral,
            )
        }
    }
}

@Composable
private fun MilestonesSection(
    status: GoalStatus,
    today: LocalDate,
    onAdd: () -> Unit,
    onToggle: (MilestoneStatus) -> Unit,
    onDelete: (MilestoneStatus) -> Unit,
) {
    val goal = status.goal
    SectionTitle(stringResource(Res.string.section_milestones), stringResource(Res.string.milestone_new), onAdd)
    if (status.milestones.isEmpty()) {
        Hint(
            stringResource(
                if (goal.period ==
                    GoalPeriod.NONE
                ) {
                    Res.string.milestones_empty
                } else {
                    Res.string.milestones_manual_only
                },
            ),
        )
        return
    }
    val colorScheme = MaterialTheme.colorScheme
    status.milestones.forEach { item ->
        val milestone = item.milestone
        val automatic = milestone.threshold != null && goal.period == GoalPeriod.NONE
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Checkbox(checked = item.reached, onCheckedChange = if (automatic) null else { _ -> onToggle(item) })
            Column(Modifier.weight(1f)) {
                Text(
                    milestone.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.reached) TextDecoration.LineThrough else null,
                )
                val meta = milestoneMeta(item, goal, automatic, today)
                if (meta.isNotEmpty()) {
                    Text(
                        meta.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.overdue) AppTheme.semanticColors.negative else colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { onDelete(item) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.action_delete))
            }
        }
    }
}

@Composable
private fun milestoneMeta(item: MilestoneStatus, goal: Goal, automatic: Boolean, today: LocalDate): List<String> {
    val milestone = item.milestone
    val reachedDay = item.reachedOn ?: milestone.reachedAt?.localDate()
    return listOfNotNull(
        milestone.threshold
            ?.takeIf { automatic }
            ?.let { stringResource(Res.string.milestone_at, formatAmount(goal.kind, goal.unit, it)) },
        when {
            !item.reached -> null
            reachedDay != null -> stringResource(Res.string.milestone_reached_on, dateLabel(reachedDay, today))
            else -> stringResource(Res.string.milestone_reached)
        },
        milestone.dueDate
            ?.takeIf { !item.reached }
            ?.let { stringResource(Res.string.milestone_due_on, dateLabel(it, today)) },
        stringResource(Res.string.milestone_overdue).takeIf { item.overdue },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinksSection(links: List<GoalLink>, onAdd: () -> Unit, onRemove: (GoalLink) -> Unit) {
    SectionTitle(stringResource(Res.string.section_links), stringResource(Res.string.link_add), onAdd)
    if (links.isEmpty()) {
        Hint(stringResource(Res.string.links_empty))
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        links.forEach { link ->
            InputChip(
                selected = false,
                onClick = { onRemove(link) },
                label = {
                    val name = link.title ?: stringResource(Res.string.link_deleted)
                    Text(
                        stringResource(link.type.label()) + ": " + name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.link_remove))
                },
            )
        }
    }
}

@Composable
private fun EntriesSection(
    status: GoalStatus,
    today: LocalDate,
    onAdd: () -> Unit,
    onDelete: (ManualEntry) -> Unit,
) {
    val goal = status.goal
    SectionTitle(stringResource(Res.string.section_entries), stringResource(Res.string.entry_add), onAdd)
    status.data.entries.take(ENTRIES_SHOWN).forEach { entry ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                // Outcome entries are measurements, not amounts added.
                val sign = if (entry.amount > 0 && goal.kind != GoalKind.OUTCOME) "+" else ""
                Text(
                    sign + formatAmount(goal.kind, goal.unit, entry.amount),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Hint(listOf(dateLabel(entry.day, today), entry.note).filter { it.isNotBlank() }.joinToString(" · "))
            }
            IconButton(onClick = { onDelete(entry) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.action_delete))
            }
        }
    }
}

@Composable
private fun EventsSection(goal: Goal, events: List<GoalEvent>, today: LocalDate) {
    SectionHeader(stringResource(Res.string.section_events))
    if (events.isEmpty()) {
        Hint(stringResource(Res.string.events_empty))
        return
    }
    events.forEach { event ->
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            val text =
                when (event.kind) {
                    GoalEventKind.RESIZED -> {
                        stringResource(
                            Res.string.event_resized,
                            event.oldLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
                            event.newLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
                        )
                    }

                    GoalEventKind.RESCHEDULED -> {
                        val none = stringResource(Res.string.no_deadline)
                        stringResource(
                            Res.string.event_rescheduled,
                            event.oldDueDate?.let { dateLabel(it, today) } ?: none,
                            event.newDueDate?.let { dateLabel(it, today) } ?: none,
                        )
                    }

                    GoalEventKind.PAUSED -> {
                        stringResource(Res.string.event_paused)
                    }

                    GoalEventKind.RESUMED -> {
                        stringResource(Res.string.event_resumed)
                    }

                    GoalEventKind.COMPLETED -> {
                        stringResource(Res.string.event_completed)
                    }

                    GoalEventKind.ABANDONED -> {
                        stringResource(Res.string.event_abandoned)
                    }

                    GoalEventKind.ARCHIVED -> {
                        stringResource(Res.string.event_archived)
                    }

                    GoalEventKind.REACTIVATED -> {
                        stringResource(Res.string.event_reactivated)
                    }
                }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Hint(
                listOfNotNull(
                    dateLabel(event.at.localDate(), today),
                    event.reason.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.event_reason, it) },
                ).joinToString(" · "),
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
        SectionHeader(text, Modifier.weight(1f))
        FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = 12.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(action, Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun NotesSection(goal: Goal) {
    if (goal.notes.isBlank()) return
    Card {
        SectionHeader(stringResource(Res.string.section_notes))
        Text(goal.notes, style = MaterialTheme.typography.bodyMedium)
    }
}
