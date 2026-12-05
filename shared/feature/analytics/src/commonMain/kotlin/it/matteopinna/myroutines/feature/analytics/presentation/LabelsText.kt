package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.analytics.domain.Insight
import it.matteopinna.myroutines.feature.analytics.domain.InsightType
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.insight_best_hours
import it.matteopinna.myroutines.feature.analytics.resources.insight_estimates_high
import it.matteopinna.myroutines.feature.analytics.resources.insight_estimates_low
import it.matteopinna.myroutines.feature.analytics.resources.insight_interruption_cause
import it.matteopinna.myroutines.feature.analytics.resources.insight_plan_too_full
import it.matteopinna.myroutines.feature.analytics.resources.insight_routine_slipping
import it.matteopinna.myroutines.feature.analytics.resources.insight_time_down
import it.matteopinna.myroutines.feature.analytics.resources.insight_time_up
import it.matteopinna.myroutines.feature.analytics.resources.why_best_hours
import it.matteopinna.myroutines.feature.analytics.resources.why_estimates
import it.matteopinna.myroutines.feature.analytics.resources.why_interruption_cause
import it.matteopinna.myroutines.feature.analytics.resources.why_plan_too_full
import it.matteopinna.myroutines.feature.analytics.resources.why_routine_slipping
import it.matteopinna.myroutines.feature.analytics.resources.why_time
import org.jetbrains.compose.resources.stringResource

/** The sentence of an insight, filled with its numbers. */
@Composable
internal fun Insight.text(): String {
    val v = values
    return when (type) {
        InsightType.TIME_UP -> {
            stringResource(Res.string.insight_time_up, v[0])
        }

        InsightType.TIME_DOWN -> {
            stringResource(Res.string.insight_time_down, v[0])
        }

        InsightType.BEST_HOURS -> {
            stringResource(Res.string.insight_best_hours, v[0], v[1], v[2])
        }

        InsightType.ESTIMATES_LOW -> {
            stringResource(Res.string.insight_estimates_low, v[0])
        }

        InsightType.ESTIMATES_HIGH -> {
            stringResource(Res.string.insight_estimates_high, v[0])
        }

        InsightType.INTERRUPTION_CAUSE -> {
            val cause = InterruptionCause.fromStorage(subject.orEmpty())
            stringResource(Res.string.insight_interruption_cause, stringResource(cause.label()).lowercase(), v[1], v[2])
        }

        InsightType.PLAN_TOO_FULL -> {
            stringResource(Res.string.insight_plan_too_full, v[0])
        }

        InsightType.ROUTINE_SLIPPING -> {
            stringResource(Res.string.insight_routine_slipping, subject.orEmpty(), v[0], v[1])
        }
    }
}

/** How the insight was worked out (spec §10: insights are explainable). */
@Composable
internal fun Insight.explanation(): String =
    when (type) {
        InsightType.TIME_UP, InsightType.TIME_DOWN -> stringResource(Res.string.why_time)
        InsightType.BEST_HOURS -> stringResource(Res.string.why_best_hours, sample)
        InsightType.ESTIMATES_LOW, InsightType.ESTIMATES_HIGH -> stringResource(Res.string.why_estimates, sample)
        InsightType.INTERRUPTION_CAUSE -> stringResource(Res.string.why_interruption_cause, sample)
        InsightType.PLAN_TOO_FULL -> stringResource(Res.string.why_plan_too_full, sample)
        InsightType.ROUTINE_SLIPPING -> stringResource(Res.string.why_routine_slipping, sample)
    }
