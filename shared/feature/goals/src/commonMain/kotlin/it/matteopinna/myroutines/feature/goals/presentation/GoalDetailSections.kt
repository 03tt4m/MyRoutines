package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.Proposal
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.forecast_confidence
import it.matteopinna.myroutines.feature.goals.resources.forecast_days
import it.matteopinna.myroutines.feature.goals.resources.forecast_days_open
import it.matteopinna.myroutines.feature.goals.resources.forecast_expected
import it.matteopinna.myroutines.feature.goals.resources.forecast_inactive
import it.matteopinna.myroutines.feature.goals.resources.forecast_needed
import it.matteopinna.myroutines.feature.goals.resources.forecast_never
import it.matteopinna.myroutines.feature.goals.resources.forecast_pace
import it.matteopinna.myroutines.feature.goals.resources.forecast_projected
import it.matteopinna.myroutines.feature.goals.resources.level_original
import it.matteopinna.myroutines.feature.goals.resources.proposal_complete
import it.matteopinna.myroutines.feature.goals.resources.proposal_keep_pace
import it.matteopinna.myroutines.feature.goals.resources.proposal_link
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower
import it.matteopinna.myroutines.feature.goals.resources.proposal_move
import it.matteopinna.myroutines.feature.goals.resources.section_forecast
import it.matteopinna.myroutines.feature.goals.resources.section_history
import it.matteopinna.myroutines.feature.goals.resources.section_subgoals
import it.matteopinna.myroutines.feature.goals.resources.section_trend
import it.matteopinna.myroutines.feature.goals.resources.subgoals_empty
import it.matteopinna.myroutines.feature.goals.resources.trend_days
import it.matteopinna.myroutines.feature.goals.resources.trend_empty
import it.matteopinna.myroutines.feature.goals.resources.value_of
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

// Sections of the goal page under the header: progress, forecast, trend, periods, milestones, links, entries, history, notes.

@Composable
internal fun Card(content: @Composable ColumnScope.() -> Unit) {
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
internal fun ProgressCard(status: GoalStatus, today: LocalDate, onProposal: (Proposal) -> Unit) {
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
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

/** Subgoals of a compound goal, each opening its own detail. */
@Composable
internal fun SubgoalsSection(status: GoalStatus, today: LocalDate, onOpen: (String) -> Unit) {
    SectionHeader(stringResource(Res.string.section_subgoals))
    if (status.subgoals.isEmpty()) {
        Hint(stringResource(Res.string.subgoals_empty))
        return
    }
    status.subgoals.forEach { child -> GoalRow(child, selected = false, today = today) { onOpen(child.goal.id) } }
}

@Composable
internal fun ForecastSection(status: GoalStatus, today: LocalDate) {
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
internal fun InfoRow(label: String, value: String) {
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
internal fun TrendSection(status: GoalStatus) {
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
internal fun PeriodsSection(status: GoalStatus, today: LocalDate) {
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
