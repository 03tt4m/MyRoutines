package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.feature.goals.domain.Confidence
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.goals.domain.Reached
import it.matteopinna.myroutines.feature.goals.domain.RiskReason
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.confidence_high
import it.matteopinna.myroutines.feature.goals.resources.confidence_low
import it.matteopinna.myroutines.feature.goals.resources.confidence_medium
import it.matteopinna.myroutines.feature.goals.resources.level_bonus
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_maximum
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_target
import it.matteopinna.myroutines.feature.goals.resources.milestone_at
import it.matteopinna.myroutines.feature.goals.resources.milestone_due_on
import it.matteopinna.myroutines.feature.goals.resources.milestone_overdue
import it.matteopinna.myroutines.feature.goals.resources.milestone_reached
import it.matteopinna.myroutines.feature.goals.resources.milestone_reached_on
import it.matteopinna.myroutines.feature.goals.resources.milestone_waiting
import it.matteopinna.myroutines.feature.goals.resources.outcome_measured
import it.matteopinna.myroutines.feature.goals.resources.outcome_no_measure
import it.matteopinna.myroutines.feature.goals.resources.outcome_range
import it.matteopinna.myroutines.feature.goals.resources.reached_bonus
import it.matteopinna.myroutines.feature.goals.resources.reached_ideal
import it.matteopinna.myroutines.feature.goals.resources.reached_minimum
import it.matteopinna.myroutines.feature.goals.resources.reached_target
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
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Text/formatting helpers for the goal detail, extracted from [GoalDetail] (SRP). */
@Composable
internal fun outcomeText(goal: Goal, measured: Double?): String {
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

@Composable
internal fun levelsText(kind: GoalKind, unit: String, levels: Levels): String =
    listOfNotNull(
        levels.minimum?.let { stringResource(Res.string.level_minimum) + " " + formatAmount(kind, unit, it) },
        stringResource(Res.string.level_target) + " " + formatAmount(kind, unit, levels.target),
        levels.ideal?.let { stringResource(Res.string.level_ideal) + " " + formatAmount(kind, unit, it) },
        levels.bonus?.let { stringResource(Res.string.level_bonus) + " " + formatAmount(kind, unit, it) },
        levels.maximum?.let { stringResource(Res.string.level_maximum) + " " + formatAmount(kind, unit, it) },
    ).joinToString(" · ")

@Composable
internal fun reasonText(reason: RiskReason, goal: Goal, today: LocalDate): String =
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
internal fun labelColorFor(status: GoalStatus) =
    if (status.goal.state.isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

@Composable
internal fun milestoneMeta(item: MilestoneStatus, goal: Goal, automatic: Boolean, today: LocalDate): List<String> {
    val zone = koinInject<ZoneProvider>().current()
    val milestone = item.milestone
    val reachedDay = item.reachedOn ?: milestone.reachedAt?.localDate(zone)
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
        item.waitingFor?.let { stringResource(Res.string.milestone_waiting, it) },
    )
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
        Reached.BONUS -> Res.string.reached_bonus
    }
