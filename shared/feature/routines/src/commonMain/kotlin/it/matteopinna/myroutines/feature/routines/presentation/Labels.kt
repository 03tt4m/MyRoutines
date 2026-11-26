package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.days_every
import it.matteopinna.myroutines.feature.routines.resources.days_none
import it.matteopinna.myroutines.feature.routines.resources.days_weekdays
import it.matteopinna.myroutines.feature.routines.resources.days_weekend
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
