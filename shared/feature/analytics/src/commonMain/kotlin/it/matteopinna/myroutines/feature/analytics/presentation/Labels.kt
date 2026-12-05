package it.matteopinna.myroutines.feature.analytics.presentation

import it.matteopinna.myroutines.feature.analytics.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.analytics.domain.Confidence
import it.matteopinna.myroutines.feature.analytics.domain.InsightNature
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.cause_notifications
import it.matteopinna.myroutines.feature.analytics.resources.cause_other
import it.matteopinna.myroutines.feature.analytics.resources.cause_people
import it.matteopinna.myroutines.feature.analytics.resources.cause_personal
import it.matteopinna.myroutines.feature.analytics.resources.cause_phone
import it.matteopinna.myroutines.feature.analytics.resources.confidence_high
import it.matteopinna.myroutines.feature.analytics.resources.confidence_low
import it.matteopinna.myroutines.feature.analytics.resources.confidence_medium
import it.matteopinna.myroutines.feature.analytics.resources.nature_fact
import it.matteopinna.myroutines.feature.analytics.resources.nature_hypothesis
import it.matteopinna.myroutines.feature.analytics.resources.nature_suggestion
import it.matteopinna.myroutines.feature.analytics.resources.outcome_abandoned
import it.matteopinna.myroutines.feature.analytics.resources.outcome_completed
import it.matteopinna.myroutines.feature.analytics.resources.outcome_interrupted
import it.matteopinna.myroutines.feature.analytics.resources.outcome_partial
import it.matteopinna.myroutines.feature.analytics.resources.period_custom
import it.matteopinna.myroutines.feature.analytics.resources.period_day
import it.matteopinna.myroutines.feature.analytics.resources.period_month
import it.matteopinna.myroutines.feature.analytics.resources.period_quarter
import it.matteopinna.myroutines.feature.analytics.resources.period_week
import it.matteopinna.myroutines.feature.analytics.resources.period_year
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

private const val TENTHS = 10

private const val MINUTE_MS = 60_000L

private const val MINUTES_IN_HOUR = 60

private val MONTHS =
    listOf(
        "gennaio",
        "febbraio",
        "marzo",
        "aprile",
        "maggio",
        "giugno",
        "luglio",
        "agosto",
        "settembre",
        "ottobre",
        "novembre",
        "dicembre",
    )

internal val SHORT_MONTHS = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")

private val WEEKDAYS = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")

internal val SHORT_WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

/** "2 h 15 min", "45 min", "0 min". */
internal fun durationText(ms: Long): String {
    val minutes = ms / MINUTE_MS
    val hours = minutes / MINUTES_IN_HOUR
    val rest = minutes % MINUTES_IN_HOUR
    return when {
        hours == 0L -> "$rest min"
        rest == 0L -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/** A value kept in tenths, Italian style: 15 becomes "1,5". */
internal fun tenthsText(tenths: Int): String = "${tenths / TENTHS},${tenths % TENTHS}"

internal fun LocalDate.shortLabel(withYear: Boolean = false): String =
    "$day ${SHORT_MONTHS[month.ordinal]}" + if (withYear) " $year" else ""

internal fun DayOfWeek.shortName(): String = SHORT_WEEKDAYS[ordinal]

/** How the selected period reads in the header: "giovedì 26 novembre", "23 – 29 novembre", "novembre 2026". */
internal fun Period.label(today: LocalDate): String {
    val otherYear = start.year != today.year || end.year != today.year
    return when (kind) {
        PeriodKind.DAY -> {
            "${WEEKDAYS[start.dayOfWeek.ordinal]} ${start.day} ${MONTHS[start.month.ordinal]}" +
                if (otherYear) " ${start.year}" else ""
        }

        PeriodKind.MONTH -> {
            "${MONTHS[start.month.ordinal]} ${start.year}"
        }

        PeriodKind.QUARTER -> {
            "${SHORT_MONTHS[start.month.ordinal]} – ${SHORT_MONTHS[end.month.ordinal]} ${start.year}"
        }

        PeriodKind.YEAR -> {
            start.year.toString()
        }

        PeriodKind.WEEK, PeriodKind.CUSTOM -> {
            if (start.month == end.month && start.year == end.year) {
                "${start.day} – ${end.day} ${MONTHS[end.month.ordinal]}" + if (otherYear) " ${end.year}" else ""
            } else {
                "${start.shortLabel(otherYear && start.year != end.year)} – ${end.shortLabel(otherYear)}"
            }
        }
    }
}

internal fun PeriodKind.label(): StringResource =
    when (this) {
        PeriodKind.DAY -> Res.string.period_day
        PeriodKind.WEEK -> Res.string.period_week
        PeriodKind.MONTH -> Res.string.period_month
        PeriodKind.QUARTER -> Res.string.period_quarter
        PeriodKind.YEAR -> Res.string.period_year
        PeriodKind.CUSTOM -> Res.string.period_custom
    }

internal fun InterruptionCause.label(): StringResource =
    when (this) {
        InterruptionCause.PEOPLE -> Res.string.cause_people
        InterruptionCause.PHONE -> Res.string.cause_phone
        InterruptionCause.NOTIFICATIONS -> Res.string.cause_notifications
        InterruptionCause.PERSONAL -> Res.string.cause_personal
        InterruptionCause.OTHER -> Res.string.cause_other
    }

internal fun ActivityOutcome.label(): StringResource =
    when (this) {
        ActivityOutcome.COMPLETED -> Res.string.outcome_completed
        ActivityOutcome.PARTIAL -> Res.string.outcome_partial
        ActivityOutcome.INTERRUPTED -> Res.string.outcome_interrupted
        ActivityOutcome.ABANDONED -> Res.string.outcome_abandoned
    }

internal fun InsightNature.label(): StringResource =
    when (this) {
        InsightNature.FACT -> Res.string.nature_fact
        InsightNature.HYPOTHESIS -> Res.string.nature_hypothesis
        InsightNature.SUGGESTION -> Res.string.nature_suggestion
    }

internal fun Confidence.label(): StringResource =
    when (this) {
        Confidence.LOW -> Res.string.confidence_low
        Confidence.MEDIUM -> Res.string.confidence_medium
        Confidence.HIGH -> Res.string.confidence_high
    }
