package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.history_duration
import it.matteopinna.myroutines.feature.routines.resources.history_duration_none
import it.matteopinna.myroutines.feature.routines.resources.history_interruptions
import it.matteopinna.myroutines.feature.routines.resources.history_interruptions_value
import it.matteopinna.myroutines.feature.routines.resources.history_rate
import it.matteopinna.myroutines.feature.routines.resources.history_rate_none
import it.matteopinna.myroutines.feature.routines.resources.history_rate_value
import it.matteopinna.myroutines.feature.routines.resources.history_streak
import it.matteopinna.myroutines.feature.routines.resources.history_streak_value
import it.matteopinna.myroutines.feature.routines.resources.history_variants
import it.matteopinna.myroutines.feature.routines.resources.streak_this_week
import it.matteopinna.myroutines.feature.routines.resources.streak_weeks
import org.jetbrains.compose.resources.stringResource

/** The figures at the top of a routine's history. */
@Composable
internal fun Metrics(state: RoutineHistoryState) {
    val stats = state.stats
    val streak = state.streak
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val rate = stats.ratePercent
        Metric(
            stringResource(Res.string.history_rate),
            if (rate == null) {
                stringResource(Res.string.history_rate_none)
            } else {
                stringResource(Res.string.history_rate_value, rate, stats.doneDays, stats.plannedDays)
            },
        )
        if (state.routine.schedule.isScheduled) {
            Metric(
                stringResource(Res.string.history_streak),
                stringResource(Res.string.history_streak_value, streak.current, streak.best),
            )
        }
        state.routine.streakRules.weeklyTarget?.let { target ->
            Metric(
                stringResource(Res.string.streak_this_week, streak.thisWeek, target),
                stringResource(Res.string.streak_weeks, streak.weeksInARow),
            )
        }
        Metric(
            stringResource(Res.string.history_duration),
            stats.averageMinutes?.let { minutesText(it) } ?: stringResource(Res.string.history_duration_none),
        )
        Metric(
            stringResource(Res.string.history_interruptions),
            stringResource(Res.string.history_interruptions_value, stats.interruptions),
        )
        if (stats.variants.isNotEmpty() && state.routine.hasVariantChoice) {
            val names = Variant.entries.associateWith { variantName(it, state.routine) }
            Metric(
                stringResource(Res.string.history_variants),
                stats.variants.entries
                    .sortedByDescending { it.value }
                    .joinToString(", ") { (variant, count) -> "${names.getValue(variant)} $count" },
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
