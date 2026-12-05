package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.section_history
import it.matteopinna.myroutines.feature.goals.resources.section_trend
import it.matteopinna.myroutines.feature.goals.resources.trend_days
import it.matteopinna.myroutines.feature.goals.resources.trend_empty
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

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
