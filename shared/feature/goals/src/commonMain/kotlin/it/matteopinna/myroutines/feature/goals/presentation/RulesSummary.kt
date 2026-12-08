package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.RuleCheck
import it.matteopinna.myroutines.feature.goals.domain.RuleMetric
import it.matteopinna.myroutines.feature.goals.domain.RuleProblem
import it.matteopinna.myroutines.feature.goals.domain.RuleSpan
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.rules_check_least
import it.matteopinna.myroutines.feature.goals.resources.rules_check_less
import it.matteopinna.myroutines.feature.goals.resources.rules_metric_count
import it.matteopinna.myroutines.feature.goals.resources.rules_metric_days
import it.matteopinna.myroutines.feature.goals.resources.rules_metric_time
import it.matteopinna.myroutines.feature.goals.resources.rules_problem_day
import it.matteopinna.myroutines.feature.goals.resources.rules_problem_days
import it.matteopinna.myroutines.feature.goals.resources.rules_problem_empty
import it.matteopinna.myroutines.feature.goals.resources.rules_problem_time
import it.matteopinna.myroutines.feature.goals.resources.rules_problem_value
import it.matteopinna.myroutines.feature.goals.resources.rules_span_day
import it.matteopinna.myroutines.feature.goals.resources.rules_span_last14
import it.matteopinna.myroutines.feature.goals.resources.rules_span_last30
import it.matteopinna.myroutines.feature.goals.resources.rules_span_last7
import it.matteopinna.myroutines.feature.goals.resources.rules_span_month
import it.matteopinna.myroutines.feature.goals.resources.rules_span_week
import it.matteopinna.myroutines.feature.goals.resources.value_of
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun RuleMetric.label(): StringResource =
    when (this) {
        RuleMetric.TIME -> Res.string.rules_metric_time
        RuleMetric.COUNT -> Res.string.rules_metric_count
        RuleMetric.ACTIVE_DAYS -> Res.string.rules_metric_days
    }

internal fun RuleSpan.label(): StringResource =
    when (this) {
        RuleSpan.DAY -> Res.string.rules_span_day
        RuleSpan.WEEK -> Res.string.rules_span_week
        RuleSpan.MONTH -> Res.string.rules_span_month
        RuleSpan.LAST_7 -> Res.string.rules_span_last7
        RuleSpan.LAST_14 -> Res.string.rules_span_last14
        RuleSpan.LAST_30 -> Res.string.rules_span_last30
    }

internal fun RuleProblem.message(): StringResource =
    when (this) {
        RuleProblem.EMPTY -> Res.string.rules_problem_empty
        RuleProblem.VALUE -> Res.string.rules_problem_value
        RuleProblem.TOO_MANY_DAYS -> Res.string.rules_problem_days
        RuleProblem.TOO_MUCH_TIME -> Res.string.rules_problem_time
        RuleProblem.DAYS_IN_A_DAY -> Res.string.rules_problem_day
    }

/** One line per condition: what it asks, where it stands and whether it holds today. */
@Composable
internal fun RulesSummary(checks: List<RuleCheck>) {
    checks.forEach { check ->
        val metric = check.rule.metric ?: return@forEach

        fun amount(value: Int) = if (metric == RuleMetric.TIME) formatClock(value.toDouble()) else value.toString()
        val text =
            stringResource(
                if (check.rule.lessThan) Res.string.rules_check_less else Res.string.rules_check_least,
                stringResource(check.rule.span.label()),
                stringResource(metric.label()),
                amount(check.value),
                amount(check.rule.value),
            )
        Text(
            (if (check.met) "✓ " else "○ ") + text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (check.met) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

/** The measured value against the target, with the bar and the levels: every kind but the conditions. */
@Composable
internal fun ValueAndLevels(status: GoalStatus, color: Color) {
    val goal = status.goal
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
}
