package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.cause_row
import it.matteopinna.myroutines.feature.analytics.resources.focus_causes
import it.matteopinna.myroutines.feature.analytics.resources.focus_longest
import it.matteopinna.myroutines.feature.analytics.resources.focus_median
import it.matteopinna.myroutines.feature.analytics.resources.focus_none
import it.matteopinna.myroutines.feature.analytics.resources.focus_outcomes
import it.matteopinna.myroutines.feature.analytics.resources.focus_rate
import it.matteopinna.myroutines.feature.analytics.resources.focus_sessions
import it.matteopinna.myroutines.feature.analytics.resources.goals_changes
import it.matteopinna.myroutines.feature.analytics.resources.goals_completed
import it.matteopinna.myroutines.feature.analytics.resources.goals_row
import it.matteopinna.myroutines.feature.analytics.resources.plan_estimates
import it.matteopinna.myroutines.feature.analytics.resources.plan_late
import it.matteopinna.myroutines.feature.analytics.resources.plan_missed
import it.matteopinna.myroutines.feature.analytics.resources.plan_none
import it.matteopinna.myroutines.feature.analytics.resources.plan_overrun_row
import it.matteopinna.myroutines.feature.analytics.resources.plan_overruns
import it.matteopinna.myroutines.feature.analytics.resources.plan_realism
import it.matteopinna.myroutines.feature.analytics.resources.plan_tasks
import it.matteopinna.myroutines.feature.analytics.resources.plan_time
import it.matteopinna.myroutines.feature.analytics.resources.reviews_rating
import it.matteopinna.myroutines.feature.analytics.resources.reviews_row
import it.matteopinna.myroutines.feature.analytics.resources.routine_detail
import it.matteopinna.myroutines.feature.analytics.resources.routine_row
import it.matteopinna.myroutines.feature.analytics.resources.section_focus
import it.matteopinna.myroutines.feature.analytics.resources.section_goals
import it.matteopinna.myroutines.feature.analytics.resources.section_plan
import it.matteopinna.myroutines.feature.analytics.resources.section_reviews
import it.matteopinna.myroutines.feature.analytics.resources.section_routines
import org.jetbrains.compose.resources.stringResource

// Report cards of the Statistics page: Focus, plan against reality, routines, goals, reviews.

@Composable
internal fun FocusSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_focus))
    val focus = report.focus
    Card {
        if (focus.sessions == 0) {
            Text(stringResource(Res.string.focus_none), style = MaterialTheme.typography.bodyMedium)
            return@Card
        }
        Text(
            "${durationText(focus.focusMs)} · ${stringResource(Res.string.focus_sessions, focus.sessions)}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "${stringResource(
                Res.string.focus_median,
                durationText(focus.medianSessionMs),
            )} · ${stringResource(Res.string.focus_longest, durationText(focus.longestSessionMs))}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        focus.interruptionsPerHourTenths?.let {
            Text(stringResource(Res.string.focus_rate, tenthsText(it)), style = MaterialTheme.typography.bodyMedium)
        }
        if (focus.outcomes.isNotEmpty()) {
            Text(stringResource(Res.string.focus_outcomes), style = MaterialTheme.typography.labelLarge)
            focus.outcomes.entries.sortedByDescending { it.value }.forEach { (outcome, count) ->
                Line(stringResource(outcome.label()), count.toString())
            }
        }
        if (focus.causes.isNotEmpty()) {
            Text(stringResource(Res.string.focus_causes), style = MaterialTheme.typography.labelLarge)
            val total = focus.causes.sumOf { it.count }.coerceAtLeast(1)
            focus.causes.forEach { cause ->
                Line(
                    stringResource(cause.cause.label()),
                    stringResource(Res.string.cause_row, cause.count, durationText(cause.durationMs)),
                )
                ShareBar(cause.count / total.toFloat(), AppTheme.semanticColors.warning)
            }
        }
    }
}

@Composable
internal fun PlanSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_plan))
    val plan = report.plan
    Card {
        if (plan.plannedTasks == 0 && plan.plannedMs == 0L && plan.estimatedTasks == 0) {
            Text(stringResource(Res.string.plan_none), style = MaterialTheme.typography.bodyMedium)
            return@Card
        }
        if (plan.plannedMs > 0) {
            Text(
                stringResource(
                    Res.string.plan_time,
                    durationText(plan.plannedMs),
                    durationText(plan.trackedOnPlannedDaysMs),
                    plan.plannedDays,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            plan.realismPercent?.let {
                Text(stringResource(Res.string.plan_realism, it), style = MaterialTheme.typography.titleMedium)
                ShareBar(it / 100f, AppTheme.semanticColors.neutral)
            }
        }
        if (plan.plannedTasks > 0) {
            Text(
                stringResource(Res.string.plan_tasks, plan.plannedTasksDone, plan.plannedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.missedTasks >
            0
        ) {
            Text(
                stringResource(Res.string.plan_missed, plan.missedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.lateTasks >
            0
        ) {
            Text(stringResource(Res.string.plan_late, plan.lateTasks), style = MaterialTheme.typography.bodyMedium)
        }
        plan.estimateMedianPercent?.let {
            Text(
                stringResource(Res.string.plan_estimates, it, plan.estimatedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.overruns.isNotEmpty()) {
            Text(stringResource(Res.string.plan_overruns), style = MaterialTheme.typography.labelLarge)
            plan.overruns.forEach {
                Line(
                    it.title,
                    stringResource(
                        Res.string.plan_overrun_row,
                        durationText(it.estimateMinutes * 60_000L),
                        durationText(it.actualMinutes * 60_000L),
                    ),
                )
            }
        }
    }
}

@Composable
internal fun RoutinesSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_routines))
    Card {
        report.routines.forEach { routine ->
            Line(routine.title, stringResource(Res.string.routine_row, routine.completed, routine.runs))
            ShareBar(routine.completionPercent / 100f, AppTheme.semanticColors.positive)
            if (routine.partial + routine.missed > 0) {
                Text(
                    stringResource(Res.string.routine_detail, routine.partial, routine.missed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun GoalsSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_goals))
    val goals = report.goals
    Card {
        Text(
            stringResource(Res.string.goals_row, goals.active, goals.completed.size, goals.abandoned),
            style = MaterialTheme.typography.bodyMedium,
        )
        goals.completed.forEach { Line(it, stringResource(Res.string.goals_completed)) }
        if (goals.resized + goals.paused > 0) {
            Text(
                stringResource(Res.string.goals_changes, goals.resized, goals.paused),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        goals.milestones.forEach { Line(it.title, it.goalTitle) }
    }
}

@Composable
internal fun ReviewsSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_reviews))
    val reviews = report.reviews
    Card {
        Text(
            stringResource(Res.string.reviews_row, reviews.closedDays, reviews.skippedDays),
            style = MaterialTheme.typography.bodyMedium,
        )
        reviews.averageRatingTenths?.let {
            Text(stringResource(Res.string.reviews_rating, tenthsText(it)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Line(title: String, detail: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
