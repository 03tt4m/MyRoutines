package it.matteopinna.myroutines.core.routine

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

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
 * - [past] holds the rules before each change, oldest first; after a change nothing is planned before
 *   [anchor], the first day of the new rule.
 */
data class RoutineSchedule(
    val days: Set<DayOfWeek> = emptySet(),
    val unit: RepeatUnit = RepeatUnit.WEEK,
    val interval: Int = 1,
    val anchor: LocalDate? = null,
    val excluded: Set<LocalDate> = emptySet(),
    val past: List<PastSchedule> = emptyList(),
) {
    /** False for a routine started only by hand. */
    val isScheduled: Boolean get() = unit == RepeatUnit.DAY || days.isNotEmpty()

    fun isPlannedOn(date: LocalDate): Boolean {
        if (date in excluded) return false
        past.firstOrNull { date < it.until }?.let { return it.isPlannedOn(date) }
        val notStarted = past.isNotEmpty() && anchor != null && date < anchor
        if (!isScheduled || notStarted) return false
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

    /** Same weekdays, unit and interval. */
    fun sameRule(other: RoutineSchedule): Boolean =
        unit == other.unit && interval == other.interval && (unit == RepeatUnit.DAY || days == other.days)

    /** The days that can be the first one of this rule, counting from [today]. */
    fun firstDayOptions(today: LocalDate): List<LocalDate> {
        if (!isScheduled) return emptyList()
        val every = interval.coerceAtLeast(1)
        val span = if (unit == RepeatUnit.DAY) every else every * DAYS_PER_WEEK
        return (0 until span.coerceAtMost(MAX_OPTION_DAYS))
            .map { today.plus(DatePeriod(days = it)) }
            .filter { unit == RepeatUnit.DAY || it.dayOfWeek in days }
    }

    /**
     * This rule taking the place of [old] on [today], with [first] as its first day. A second change on
     * the same day keeps what was there before the first one.
     */
    fun replacing(old: RoutineSchedule, today: LocalDate, first: LocalDate): RoutineSchedule {
        val kept =
            if (old.past.lastOrNull()?.until == today) {
                old.past
            } else {
                old.past + PastSchedule(today, old.days, old.unit, old.interval, old.anchor)
            }
        return copy(anchor = first, past = kept)
    }

    fun storedPast(): String = past.joinToString(";") { it.stored() }

    /** Values outside the editor's range are brought back within it. */
    fun normalized(): RoutineSchedule = copy(interval = interval.coerceIn(1, maxInterval(unit)))

    /** Weekday bits for storage. A day schedule stores every day, so an older app shows it daily. */
    fun storedDays(): Int = if (unit == RepeatUnit.DAY) ALL_DAYS_BITS else days.toBits()

    fun storedExcluded(): String = excluded.sorted().joinToString(",")

    companion object {
        const val MAX_WEEKS = 52
        const val MAX_DAYS = 365
        private const val DAYS_PER_WEEK = 7
        private const val MAX_OPTION_DAYS = 28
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
            past: String? = null,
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
                    past = PastSchedule.fromStorage(past.orEmpty()),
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
