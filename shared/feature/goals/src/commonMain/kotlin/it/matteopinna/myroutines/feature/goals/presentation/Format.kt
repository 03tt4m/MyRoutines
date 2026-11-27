package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Confidence
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.GoalWindow
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.domain.Reached
import it.matteopinna.myroutines.feature.goals.domain.RiskLevel
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.amount_days
import it.matteopinna.myroutines.feature.goals.resources.amount_goals
import it.matteopinna.myroutines.feature.goals.resources.amount_hours
import it.matteopinna.myroutines.feature.goals.resources.amount_hours_minutes
import it.matteopinna.myroutines.feature.goals.resources.amount_minutes
import it.matteopinna.myroutines.feature.goals.resources.amount_one_day
import it.matteopinna.myroutines.feature.goals.resources.amount_one_goal
import it.matteopinna.myroutines.feature.goals.resources.amount_percent
import it.matteopinna.myroutines.feature.goals.resources.confidence_high
import it.matteopinna.myroutines.feature.goals.resources.confidence_low
import it.matteopinna.myroutines.feature.goals.resources.confidence_medium
import it.matteopinna.myroutines.feature.goals.resources.kind_completion
import it.matteopinna.myroutines.feature.goals.resources.kind_compound
import it.matteopinna.myroutines.feature.goals.resources.kind_consistency
import it.matteopinna.myroutines.feature.goals.resources.kind_frequency
import it.matteopinna.myroutines.feature.goals.resources.kind_outcome
import it.matteopinna.myroutines.feature.goals.resources.kind_quantity
import it.matteopinna.myroutines.feature.goals.resources.kind_time
import it.matteopinna.myroutines.feature.goals.resources.link_category
import it.matteopinna.myroutines.feature.goals.resources.link_project
import it.matteopinna.myroutines.feature.goals.resources.link_routine
import it.matteopinna.myroutines.feature.goals.resources.link_tag
import it.matteopinna.myroutines.feature.goals.resources.link_task
import it.matteopinna.myroutines.feature.goals.resources.period_day
import it.matteopinna.myroutines.feature.goals.resources.period_month
import it.matteopinna.myroutines.feature.goals.resources.period_none
import it.matteopinna.myroutines.feature.goals.resources.period_week
import it.matteopinna.myroutines.feature.goals.resources.period_year
import it.matteopinna.myroutines.feature.goals.resources.rate_per_day
import it.matteopinna.myroutines.feature.goals.resources.rate_per_week
import it.matteopinna.myroutines.feature.goals.resources.reached_ideal
import it.matteopinna.myroutines.feature.goals.resources.reached_minimum
import it.matteopinna.myroutines.feature.goals.resources.reached_target
import it.matteopinna.myroutines.feature.goals.resources.risk_at_risk
import it.matteopinna.myroutines.feature.goals.resources.risk_done
import it.matteopinna.myroutines.feature.goals.resources.risk_no_data
import it.matteopinna.myroutines.feature.goals.resources.risk_off_track
import it.matteopinna.myroutines.feature.goals.resources.risk_on_track
import it.matteopinna.myroutines.feature.goals.resources.risk_open_ended
import it.matteopinna.myroutines.feature.goals.resources.risk_too_early
import it.matteopinna.myroutines.feature.goals.resources.state_abandoned
import it.matteopinna.myroutines.feature.goals.resources.state_active
import it.matteopinna.myroutines.feature.goals.resources.state_archived
import it.matteopinna.myroutines.feature.goals.resources.state_completed
import it.matteopinna.myroutines.feature.goals.resources.state_paused
import it.matteopinna.myroutines.feature.goals.resources.window_from
import it.matteopinna.myroutines.feature.goals.resources.window_from_to
import it.matteopinna.myroutines.feature.goals.resources.window_today
import it.matteopinna.myroutines.feature.goals.resources.window_until
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val MINUTES_PER_HOUR = 60
private const val DAYS_PER_WEEK = 7

/** "12", "12,5", "0,25": at most [decimals] decimals, Italian comma, no trailing zeros. */
fun formatNumber(value: Double, decimals: Int = 1): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = (abs(value) * factor).roundToLong()
    val whole = scaled / factor
    val fraction = (scaled % factor).toString().padStart(decimals, '0').trimEnd('0')
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole,$fraction"
}

/** Reads "1,5" or "1.5"; null for anything that is not a number. */
fun parseNumber(text: String): Double? =
    text
        .trim()
        .replace(',', '.')
        .takeIf { it.isNotEmpty() }
        ?.toDoubleOrNull()
        ?.takeIf { !it.isNaN() && !it.isInfinite() }

/** A value in the goal's measure: "3 h 20 min", "4 giorni", "12,5 pagine", "60%". */
@Composable
fun formatAmount(kind: GoalKind, unit: String, value: Double): String =
    when (kind) {
        GoalKind.TIME -> {
            val minutes = value.roundToInt()
            val hours = minutes / MINUTES_PER_HOUR
            val rest = abs(minutes % MINUTES_PER_HOUR)
            when {
                hours == 0 -> stringResource(Res.string.amount_minutes, minutes)
                rest == 0 -> stringResource(Res.string.amount_hours, hours)
                else -> stringResource(Res.string.amount_hours_minutes, hours, rest)
            }
        }

        GoalKind.FREQUENCY, GoalKind.CONSISTENCY -> {
            if (value == 1.0) {
                stringResource(Res.string.amount_one_day)
            } else {
                stringResource(Res.string.amount_days, formatNumber(value))
            }
        }

        GoalKind.QUANTITY, GoalKind.OUTCOME -> {
            listOf(formatNumber(value), unit.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        }

        GoalKind.COMPOUND -> {
            if (value == 1.0) {
                stringResource(Res.string.amount_one_goal)
            } else {
                stringResource(Res.string.amount_goals, formatNumber(value))
            }
        }

        GoalKind.COMPLETION -> {
            stringResource(Res.string.amount_percent, formatNumber(value))
        }
    }

/** A pace: per week for frequency (days per day reads badly), per day otherwise. */
@Composable
fun formatRate(kind: GoalKind, unit: String, perDay: Double): String =
    if (kind == GoalKind.FREQUENCY) {
        stringResource(Res.string.rate_per_week, formatAmount(kind, unit, (perDay * DAYS_PER_WEEK).coerceAtMost(7.0)))
    } else {
        stringResource(Res.string.rate_per_day, formatAmount(kind, unit, perDay))
    }

@Composable
fun dateLabel(date: LocalDate, today: LocalDate): String = shortDateLabel(date, today)

@Composable
fun windowLabel(window: GoalWindow, period: GoalPeriod, today: LocalDate): String {
    val end = window.end
    return when {
        period == GoalPeriod.DAY -> {
            stringResource(Res.string.window_today)
        }

        end == null -> {
            stringResource(Res.string.window_from, dateLabel(window.start, today))
        }

        period == GoalPeriod.NONE && window.start <= today -> {
            stringResource(
                Res.string.window_until,
                dateLabel(end, today),
            )
        }

        else -> {
            stringResource(Res.string.window_from_to, dateLabel(window.start, today), dateLabel(end, today))
        }
    }
}

fun GoalKind.label(): StringResource =
    when (this) {
        GoalKind.TIME -> Res.string.kind_time
        GoalKind.FREQUENCY -> Res.string.kind_frequency
        GoalKind.QUANTITY -> Res.string.kind_quantity
        GoalKind.COMPLETION -> Res.string.kind_completion
        GoalKind.CONSISTENCY -> Res.string.kind_consistency
        GoalKind.OUTCOME -> Res.string.kind_outcome
        GoalKind.COMPOUND -> Res.string.kind_compound
    }

fun GoalPeriod.label(): StringResource =
    when (this) {
        GoalPeriod.NONE -> Res.string.period_none
        GoalPeriod.DAY -> Res.string.period_day
        GoalPeriod.WEEK -> Res.string.period_week
        GoalPeriod.MONTH -> Res.string.period_month
        GoalPeriod.YEAR -> Res.string.period_year
    }

fun GoalState.label(): StringResource =
    when (this) {
        GoalState.ACTIVE -> Res.string.state_active
        GoalState.PAUSED -> Res.string.state_paused
        GoalState.COMPLETED -> Res.string.state_completed
        GoalState.ABANDONED -> Res.string.state_abandoned
        GoalState.ARCHIVED -> Res.string.state_archived
    }

fun LinkType.label(): StringResource =
    when (this) {
        LinkType.PROJECT -> Res.string.link_project
        LinkType.TASK -> Res.string.link_task
        LinkType.ROUTINE -> Res.string.link_routine
        LinkType.CATEGORY -> Res.string.link_category
        LinkType.TAG -> Res.string.link_tag
    }

fun Confidence.label(): StringResource =
    when (this) {
        Confidence.LOW -> Res.string.confidence_low
        Confidence.MEDIUM -> Res.string.confidence_medium
        Confidence.HIGH -> Res.string.confidence_high
    }

fun Reached.label(): StringResource? =
    when (this) {
        Reached.NONE -> null
        Reached.MINIMUM -> Res.string.reached_minimum
        Reached.TARGET -> Res.string.reached_target
        Reached.IDEAL -> Res.string.reached_ideal
    }

/** The badge of a goal: its risk while active, its state otherwise. */
fun GoalStatus.badge(): StringResource =
    if (goal.state != GoalState.ACTIVE) {
        goal.state.label()
    } else {
        when (risk.level) {
            RiskLevel.DONE -> Res.string.risk_done
            RiskLevel.ON_TRACK -> Res.string.risk_on_track
            RiskLevel.AT_RISK -> Res.string.risk_at_risk
            RiskLevel.OFF_TRACK -> Res.string.risk_off_track
            RiskLevel.TOO_EARLY -> Res.string.risk_too_early
            RiskLevel.OPEN_ENDED -> Res.string.risk_open_ended
            RiskLevel.NO_DATA -> Res.string.risk_no_data
            RiskLevel.INACTIVE -> goal.state.label()
        }
    }

@Composable
fun RiskLevel.color(): Color {
    val semantic = AppTheme.semanticColors
    return when (this) {
        RiskLevel.DONE, RiskLevel.ON_TRACK -> semantic.positive
        RiskLevel.AT_RISK -> semantic.warning
        RiskLevel.OFF_TRACK -> semantic.negative
        else -> semantic.neutral
    }
}
