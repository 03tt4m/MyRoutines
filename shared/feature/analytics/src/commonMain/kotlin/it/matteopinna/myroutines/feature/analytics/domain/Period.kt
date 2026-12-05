package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val LAST_MONTH = 12
private const val LAST_DAY_OF_DECEMBER = 31

enum class PeriodKind {
    DAY,
    WEEK,
    MONTH,
    QUARTER,
    YEAR,
    CUSTOM,
}

/** A span of whole local days, [start] and [end] included (spec §10 Periods). Weeks start on Monday. */
data class Period(
    val kind: PeriodKind,
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(start <= end) { "Period ends before it starts" }
    }

    val days: Int get() = start.daysUntil(end) + 1

    val dates: List<LocalDate> get() = (0 until days).map { start.plus(it, DateTimeUnit.DAY) }

    operator fun contains(day: LocalDate): Boolean = day in start..end

    /** The same kind of period [steps] times later (or earlier when negative). A custom span moves by its length. */
    fun shift(steps: Int): Period =
        when (kind) {
            PeriodKind.DAY -> {
                of(kind, start.plus(steps, DateTimeUnit.DAY))
            }

            PeriodKind.WEEK -> {
                of(kind, start.plus(steps * DAYS_IN_WEEK, DateTimeUnit.DAY))
            }

            PeriodKind.MONTH -> {
                of(kind, start.plus(steps, DateTimeUnit.MONTH))
            }

            PeriodKind.QUARTER -> {
                of(kind, start.plus(steps * MONTHS_IN_QUARTER, DateTimeUnit.MONTH))
            }

            PeriodKind.YEAR -> {
                of(kind, start.plus(steps, DateTimeUnit.YEAR))
            }

            PeriodKind.CUSTOM -> {
                custom(
                    start.plus(steps * days, DateTimeUnit.DAY),
                    end.plus(steps * days, DateTimeUnit.DAY),
                )
            }
        }

    /** The period the comparisons use: the one right before, of the same kind and length. */
    fun previous(): Period = shift(-1)

    companion object {
        private const val DAYS_IN_WEEK = 7
        private const val MONTHS_IN_QUARTER = 3

        /** The period of [kind] that contains [day]. A custom period starts as the 30 days ending on [day]. */
        fun of(kind: PeriodKind, day: LocalDate): Period =
            when (kind) {
                PeriodKind.DAY -> {
                    Period(kind, day, day)
                }

                PeriodKind.WEEK -> {
                    val monday = day.minus(day.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal, DateTimeUnit.DAY)
                    Period(kind, monday, monday.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY))
                }

                PeriodKind.MONTH -> {
                    val first = LocalDate(day.year, day.month.number, 1)
                    Period(kind, first, first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY))
                }

                PeriodKind.QUARTER -> {
                    val firstMonth = (day.month.number - 1) / MONTHS_IN_QUARTER * MONTHS_IN_QUARTER + 1
                    val first = LocalDate(day.year, firstMonth, 1)
                    Period(kind, first, first.plus(MONTHS_IN_QUARTER, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY))
                }

                PeriodKind.YEAR -> {
                    Period(kind, LocalDate(day.year, 1, 1), LocalDate(day.year, LAST_MONTH, LAST_DAY_OF_DECEMBER))
                }

                PeriodKind.CUSTOM -> {
                    custom(day.minus(DEFAULT_CUSTOM_DAYS - 1, DateTimeUnit.DAY), day)
                }
            }

        fun custom(start: LocalDate, end: LocalDate): Period =
            if (start <= end) Period(PeriodKind.CUSTOM, start, end) else Period(PeriodKind.CUSTOM, end, start)

        const val DEFAULT_CUSTOM_DAYS = 30
    }
}
