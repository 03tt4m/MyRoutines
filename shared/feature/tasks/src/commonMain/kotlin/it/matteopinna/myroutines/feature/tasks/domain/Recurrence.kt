package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

enum class RepeatFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    ;

    companion object {
        fun fromStorage(value: String): RepeatFrequency = entries.firstOrNull { it.name == value } ?: DAILY
    }
}

/** SCHEDULE: dates follow the rule. COMPLETION: the next date counts from the day the last one was closed. */
enum class RepeatAnchor {
    SCHEDULE,
    COMPLETION,
    ;

    companion object {
        fun fromStorage(value: String): RepeatAnchor = if (value == COMPLETION.name) COMPLETION else SCHEDULE
    }
}

/** What happens to an occurrence left open when a newer one is due. */
enum class MissedOccurrences {
    KEEP,
    SKIP,
    ;

    companion object {
        fun fromStorage(value: String): MissedOccurrences = if (value == SKIP.name) SKIP else KEEP
    }
}

/**
 * How a task repeats (spec §3 Recurrence). Monthly and yearly dates keep the day of [start]; a month
 * without that day uses its last one, because a task on the 31st still has to be done in April.
 */
data class RecurrenceRule(
    val frequency: RepeatFrequency = RepeatFrequency.WEEKLY,
    val interval: Int = 1,
    val days: Set<DayOfWeek> = emptySet(),
    val anchor: RepeatAnchor = RepeatAnchor.SCHEDULE,
    val until: LocalDate? = null,
    val maxCount: Int? = null,
    val horizonDays: Int = 0,
    val missed: MissedOccurrences = MissedOccurrences.KEEP,
    val keepDays: Int? = null,
) {
    /** Weekdays actually used: a weekly rule without days repeats on the weekday of [start]. */
    fun effectiveDays(start: LocalDate): Set<DayOfWeek> = days.ifEmpty { setOf(start.dayOfWeek) }

    fun validate(start: LocalDate): AppError.Validation? =
        when {
            interval !in 1..MAX_INTERVAL -> AppError.Validation("interval", "Interval out of range")
            until != null && until < start -> AppError.Validation("until", "End before start")
            maxCount != null && maxCount < 1 -> AppError.Validation("maxCount", "Count below one")
            horizonDays !in 0..MAX_HORIZON_DAYS -> AppError.Validation("horizonDays", "Horizon out of range")
            keepDays != null && keepDays < 1 -> AppError.Validation("keepDays", "Retention below one day")
            else -> null
        }

    /** The first date of the schedule after [date], aligned to [start]; null past [until]. */
    fun nextAfter(date: LocalDate, start: LocalDate): LocalDate? {
        val next =
            if (date < start) {
                firstOnOrAfter(start)
            } else {
                when (frequency) {
                    RepeatFrequency.DAILY -> {
                        val steps = start.daysUntil(date) / interval + 1
                        start.plus(steps * interval, DateTimeUnit.DAY)
                    }

                    RepeatFrequency.WEEKLY -> {
                        nextWeekly(date, start)
                    }

                    RepeatFrequency.MONTHLY -> {
                        nextByMonths(date, start, interval)
                    }

                    RepeatFrequency.YEARLY -> {
                        nextByMonths(date, start, interval * MONTHS_PER_YEAR)
                    }
                }
            }
        return next.takeUnless { until != null && it > until }
    }

    /** For [RepeatAnchor.COMPLETION]: one interval after the day the occurrence was closed. */
    fun nextFromCompletion(closedOn: LocalDate): LocalDate? {
        val next =
            when (frequency) {
                RepeatFrequency.DAILY -> closedOn.plus(interval, DateTimeUnit.DAY)
                RepeatFrequency.WEEKLY -> closedOn.plus(interval * DAYS_PER_WEEK, DateTimeUnit.DAY)
                RepeatFrequency.MONTHLY -> addMonths(closedOn, interval, closedOn.day)
                RepeatFrequency.YEARLY -> addMonths(closedOn, interval * MONTHS_PER_YEAR, closedOn.day)
            }
        return next.takeUnless { until != null && it > until }
    }

    private fun firstOnOrAfter(start: LocalDate): LocalDate =
        if (frequency == RepeatFrequency.WEEKLY && start.dayOfWeek !in effectiveDays(start)) {
            nextWeekly(start, start)
        } else {
            start
        }

    private fun nextWeekly(date: LocalDate, start: LocalDate): LocalDate {
        val selected = effectiveDays(start)
        val startMonday = start.minus(start.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
        var candidate = date.plus(1, DateTimeUnit.DAY)
        // Within interval + 1 weeks there is always a selected day of an active week.
        repeat((interval + 1) * DAYS_PER_WEEK) {
            val week = startMonday.daysUntil(candidate) / DAYS_PER_WEEK
            if (week % interval == 0 && candidate.dayOfWeek in selected) return candidate
            candidate = candidate.plus(1, DateTimeUnit.DAY)
        }
        error("No weekly date found")
    }

    private fun nextByMonths(date: LocalDate, start: LocalDate, step: Int): LocalDate {
        val elapsed = monthIndex(date) - monthIndex(start)
        var steps = maxOf(0, elapsed / step)
        while (true) {
            val candidate = addMonths(start, steps * step, start.day)
            if (candidate > date) return candidate
            steps++
        }
    }

    companion object {
        const val MAX_INTERVAL = 99
        const val MAX_HORIZON_DAYS = 60
        private const val DAYS_PER_WEEK = 7
        private const val MONTHS_PER_YEAR = 12

        private fun monthIndex(date: LocalDate): Int = date.year * MONTHS_PER_YEAR + date.month.number - 1

        /** [months] after [from], on [day] or on the last day of a shorter month. */
        internal fun addMonths(from: LocalDate, months: Int, day: Int): LocalDate {
            val index = monthIndex(from) + months
            val year = index / MONTHS_PER_YEAR
            val month = index % MONTHS_PER_YEAR + 1
            val first = LocalDate(year, month, 1)
            val length = first.daysUntil(first.plus(1, DateTimeUnit.MONTH))
            return LocalDate(year, month, minOf(day, length))
        }
    }
}

/** Weekday bitmask as stored: Monday = 1 ... Sunday = 64, like routine.days. */
fun Set<DayOfWeek>.toMask(): Long = fold(0L) { mask, day -> mask or (1L shl (day.isoDayNumber - 1)) }

fun daysFromMask(mask: Long): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1L shl (it.isoDayNumber - 1)) != 0L }.toSet()
