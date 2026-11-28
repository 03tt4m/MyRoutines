package it.matteopinna.myroutines.core.routine

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus

/** How a routine repeats (spec §4 Scheduling): on weekdays every N weeks, or every N days. */
enum class RepeatUnit {
    WEEK,
    DAY,
    ;

    companion object {
        fun fromStorage(value: String?): RepeatUnit = if (value == DAY.name) DAY else WEEK
    }
}

/**
 * When a routine is planned (step 4b). Routines, the calendar feed, reminders and the Google copy all
 * read the `routine` row, so the rule lives here (ADR 0002, shared contracts) instead of in each module.
 *
 * - [RepeatUnit.WEEK]: on [days], every [interval] weeks counted from the week of [anchor]. No days
 *   means "only when started by hand".
 * - [RepeatUnit.DAY]: every [interval] days from [anchor]; [days] is ignored.
 * - [excluded] dates are never planned.
 */
data class RoutineSchedule(
    val days: Set<DayOfWeek> = emptySet(),
    val unit: RepeatUnit = RepeatUnit.WEEK,
    val interval: Int = 1,
    val anchor: LocalDate? = null,
    val excluded: Set<LocalDate> = emptySet(),
) {
    /** False for a routine started only by hand. */
    val isScheduled: Boolean get() = unit == RepeatUnit.DAY || days.isNotEmpty()

    fun isPlannedOn(date: LocalDate): Boolean {
        if (!isScheduled || date in excluded) return false
        val every = interval.coerceAtLeast(1)
        val start = anchor ?: EPOCH_MONDAY
        return when (unit) {
            RepeatUnit.DAY -> {
                start.daysUntil(date).mod(every) == 0
            }

            RepeatUnit.WEEK -> {
                val weeks = mondayOf(start).daysUntil(mondayOf(date)) / DAYS_PER_WEEK
                date.dayOfWeek in days && weeks.mod(every) == 0
            }
        }
    }

    /** Values outside the editor's range are brought back within it. */
    fun normalized(): RoutineSchedule = copy(interval = interval.coerceIn(1, maxInterval(unit)))

    /** Weekday bits for storage. A day schedule stores every day, so an older app shows it daily. */
    fun storedDays(): Int = if (unit == RepeatUnit.DAY) ALL_DAYS_BITS else days.toBits()

    fun storedExcluded(): String = excluded.sorted().joinToString(",")

    companion object {
        const val MAX_WEEKS = 52
        const val MAX_DAYS = 365
        private const val DAYS_PER_WEEK = 7
        private const val ALL_DAYS_BITS = 127

        /** A Monday, so week counting without an anchor is the same on every device. */
        private val EPOCH_MONDAY = LocalDate(1970, 1, 5)

        fun maxInterval(unit: RepeatUnit): Int = if (unit == RepeatUnit.DAY) MAX_DAYS else MAX_WEEKS

        /** From the `routine` columns `days`, `repeat_unit`, `repeat_interval`, `anchor_day`, `excluded_dates`. */
        fun fromStorage(
            days: Long,
            unit: String?,
            interval: Long?,
            anchor: String?,
            excluded: String?,
        ): RoutineSchedule =
            RepeatUnit.fromStorage(unit).let { repeat ->
                RoutineSchedule(
                    // A day schedule ignores the weekdays it stores for older apps.
                    days = if (repeat == RepeatUnit.DAY) emptySet() else daysFromBits(days.toInt()),
                    unit = repeat,
                    interval = (interval ?: 1L).toInt().coerceAtLeast(1),
                    anchor = anchor?.let(::parseDate),
                    excluded =
                        excluded
                            .orEmpty()
                            .split(',')
                            .mapNotNull(::parseDate)
                            .toSet(),
                )
            }

        private fun parseDate(value: String): LocalDate? =
            value.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        private fun mondayOf(date: LocalDate): LocalDate = date.minus(DatePeriod(days = date.dayOfWeek.ordinal))
    }
}

/** Bitmask used in storage: Monday = 1 ... Sunday = 64. */
fun Set<DayOfWeek>.toBits(): Int = sumOf { 1 shl it.ordinal }

fun daysFromBits(bits: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) { bits and (1 shl it.ordinal) != 0 }
