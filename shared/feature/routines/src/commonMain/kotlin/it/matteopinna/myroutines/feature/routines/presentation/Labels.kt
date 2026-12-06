package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.completion_manual
import it.matteopinna.myroutines.feature.routines.resources.completion_steps
import it.matteopinna.myroutines.feature.routines.resources.completion_steps_time
import it.matteopinna.myroutines.feature.routines.resources.completion_time
import it.matteopinna.myroutines.feature.routines.resources.days_every
import it.matteopinna.myroutines.feature.routines.resources.days_none
import it.matteopinna.myroutines.feature.routines.resources.days_weekdays
import it.matteopinna.myroutines.feature.routines.resources.days_weekend
import it.matteopinna.myroutines.feature.routines.resources.energy_high
import it.matteopinna.myroutines.feature.routines.resources.energy_low
import it.matteopinna.myroutines.feature.routines.resources.energy_medium
import it.matteopinna.myroutines.feature.routines.resources.kind_checklist
import it.matteopinna.myroutines.feature.routines.resources.kind_custom
import it.matteopinna.myroutines.feature.routines.resources.kind_evening
import it.matteopinna.myroutines.feature.routines.resources.kind_habit
import it.matteopinna.myroutines.feature.routines.resources.kind_morning
import it.matteopinna.myroutines.feature.routines.resources.kind_preparation
import it.matteopinna.myroutines.feature.routines.resources.kind_review
import it.matteopinna.myroutines.feature.routines.resources.kind_study
import it.matteopinna.myroutines.feature.routines.resources.kind_work
import it.matteopinna.myroutines.feature.routines.resources.kind_workout
import it.matteopinna.myroutines.feature.routines.resources.profile_free
import it.matteopinna.myroutines.feature.routines.resources.profile_low_time
import it.matteopinna.myroutines.feature.routines.resources.profile_normal
import it.matteopinna.myroutines.feature.routines.resources.profile_recovery
import it.matteopinna.myroutines.feature.routines.resources.profile_study
import it.matteopinna.myroutines.feature.routines.resources.profile_travel
import it.matteopinna.myroutines.feature.routines.resources.profile_workout
import it.matteopinna.myroutines.feature.routines.resources.schedule_every_days
import it.matteopinna.myroutines.feature.routines.resources.schedule_every_n_weeks_text
import it.matteopinna.myroutines.feature.routines.resources.state_abandoned
import it.matteopinna.myroutines.feature.routines.resources.state_completed
import it.matteopinna.myroutines.feature.routines.resources.state_partial
import it.matteopinna.myroutines.feature.routines.resources.state_paused
import it.matteopinna.myroutines.feature.routines.resources.state_running
import it.matteopinna.myroutines.feature.routines.resources.state_skipped
import it.matteopinna.myroutines.feature.routines.resources.step_conditional
import it.matteopinna.myroutines.feature.routines.resources.step_mandatory
import it.matteopinna.myroutines.feature.routines.resources.step_optional
import it.matteopinna.myroutines.feature.routines.resources.step_recommended
import it.matteopinna.myroutines.feature.routines.resources.variant_full
import it.matteopinna.myroutines.feature.routines.resources.variant_short
import it.matteopinna.myroutines.feature.routines.resources.variant_standard
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private val SHORT_DAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")
private val WEEKDAYS = DayOfWeek.entries.take(5).toSet()
private val WEEKEND = DayOfWeek.entries.drop(5).toSet()

internal fun DayOfWeek.shortLabel(): String = SHORT_DAYS[ordinal]

internal fun RoutineKind.label(): StringResource =
    when (this) {
        RoutineKind.MORNING -> Res.string.kind_morning
        RoutineKind.EVENING -> Res.string.kind_evening
        RoutineKind.STUDY -> Res.string.kind_study
        RoutineKind.WORKOUT -> Res.string.kind_workout
        RoutineKind.PREPARATION -> Res.string.kind_preparation
        RoutineKind.REVIEW -> Res.string.kind_review
        RoutineKind.WORK -> Res.string.kind_work
        RoutineKind.HABIT -> Res.string.kind_habit
        RoutineKind.CHECKLIST -> Res.string.kind_checklist
        RoutineKind.CUSTOM -> Res.string.kind_custom
    }

internal fun Variant.label(): StringResource =
    when (this) {
        Variant.SHORT -> Res.string.variant_short
        Variant.STANDARD -> Res.string.variant_standard
        Variant.FULL -> Res.string.variant_full
    }

/** Label for a day-profile name stored in a trigger; null for an unknown name. */
internal fun String.profileLabel(): StringResource? =
    when (this) {
        "NORMAL" -> Res.string.profile_normal
        "STUDY" -> Res.string.profile_study
        "WORKOUT" -> Res.string.profile_workout
        "FREE" -> Res.string.profile_free
        "RECOVERY" -> Res.string.profile_recovery
        "LOW_TIME" -> Res.string.profile_low_time
        "TRAVEL" -> Res.string.profile_travel
        else -> null
    }

internal fun Energy.label(): StringResource =
    when (this) {
        Energy.LOW -> Res.string.energy_low
        Energy.MEDIUM -> Res.string.energy_medium
        Energy.HIGH -> Res.string.energy_high
    }

/** "Ogni giorno", "Nei giorni feriali", "lun, mer, ven", "Solo quando la avvii". */
@Composable
internal fun daysText(days: Set<DayOfWeek>): String =
    when {
        days.isEmpty() -> stringResource(Res.string.days_none)
        days.size == 7 -> stringResource(Res.string.days_every)
        days == WEEKDAYS -> stringResource(Res.string.days_weekdays)
        days == WEEKEND -> stringResource(Res.string.days_weekend)
        else -> days.sortedBy { it.ordinal }.joinToString(", ") { it.shortLabel() }
    }

internal fun LocalTime.text(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

/** "4:05" or "1:02:03". */
internal fun clockText(duration: Duration): String {
    val total = duration.inWholeSeconds.coerceAtLeast(0)
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) "$hours:$mm:$ss" else "$minutes:$ss"
}

internal fun minutesText(minutes: Int): String {
    val duration = minutes.minutes
    val hours = duration.inWholeHours
    val rest = minutes % 60
    return when {
        hours == 0L -> "$minutes min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/** "lun, mer", "Ogni 3 giorni", "Nei giorni feriali, ogni 2 settimane", "Solo quando la avvii". */
@Composable
internal fun scheduleText(schedule: RoutineSchedule): String =
    when {
        schedule.unit == RepeatUnit.DAY && schedule.interval == 1 -> {
            stringResource(Res.string.days_every)
        }

        schedule.unit == RepeatUnit.DAY -> {
            stringResource(Res.string.schedule_every_days, schedule.interval)
        }

        schedule.interval > 1 && schedule.days.isNotEmpty() -> {
            stringResource(Res.string.schedule_every_n_weeks_text, daysText(schedule.days), schedule.interval)
        }

        else -> {
            daysText(schedule.days)
        }
    }

internal fun Requirement.label(): StringResource =
    when (this) {
        Requirement.MANDATORY -> Res.string.step_mandatory
        Requirement.RECOMMENDED -> Res.string.step_recommended
        Requirement.OPTIONAL -> Res.string.step_optional
        Requirement.CONDITIONAL -> Res.string.step_conditional
    }

internal fun CompletionRule.label(): StringResource =
    when (this) {
        CompletionRule.STEPS -> Res.string.completion_steps
        CompletionRule.TIME -> Res.string.completion_time
        CompletionRule.STEPS_AND_TIME -> Res.string.completion_steps_time
        CompletionRule.MANUAL -> Res.string.completion_manual
    }

internal fun RunState.label(): StringResource =
    when (this) {
        RunState.RUNNING -> Res.string.state_running
        RunState.PAUSED -> Res.string.state_paused
        RunState.COMPLETED -> Res.string.state_completed
        RunState.PARTIAL -> Res.string.state_partial
        RunState.SKIPPED -> Res.string.state_skipped
        RunState.ABANDONED -> Res.string.state_abandoned
    }
