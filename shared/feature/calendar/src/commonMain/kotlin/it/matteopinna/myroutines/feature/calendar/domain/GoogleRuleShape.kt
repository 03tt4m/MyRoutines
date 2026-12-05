package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private const val MAX_MONTHLY_POSITION = 5

/** The BYDAY part of a rule: the weekdays and, for a monthly rule, which one of the month. */
internal data class ByDay(
    val days: Set<DayOfWeek>,
    val ordinal: Int?,
)

/** Which occurrence in a month, counted from the start (1 to 5) or from the end (-1 to -5). */
internal fun Int.isMonthlyPosition(): Boolean = this != 0 && this in -MAX_MONTHLY_POSITION..MAX_MONTHLY_POSITION

/** The parts of a rule already read, before deciding whether the editor can show them. */
internal data class RuleShape(
    val frequency: Frequency,
    val interval: Int,
    val byDay: ByDay?,
    val bySetPosition: Int?,
    val count: Int?,
) {
    private val days: Set<DayOfWeek>? get() = byDay?.days

    private val ordinal: Int? get() = byDay?.ordinal

    /** Whether the editor supports this combination of parts. */
    fun isSupported(values: Map<String, String>): Boolean =
        daysAreSupported() && monthlyIsSupported(values) && positionIsSupported() && limitsAreSupported(values)

    private fun daysAreSupported(): Boolean {
        val daysFit = days == null || frequency == Frequency.WEEKLY || frequency == Frequency.MONTHLY
        val ordinalFits = ordinal == null || (frequency == Frequency.MONTHLY && days?.size == 1)
        return daysFit && ordinalFits
    }

    private fun monthlyIsSupported(values: Map<String, String>): Boolean {
        if (frequency != Frequency.MONTHLY) return true
        val twoWaysToPickADay = values["BYMONTHDAY"] != null && byDay != null
        val daysWithoutPosition = days != null && ordinal == null && bySetPosition == null
        return !twoWaysToPickADay && !daysWithoutPosition
    }

    private fun positionIsSupported(): Boolean {
        val position = bySetPosition ?: return true
        val monthly = frequency == Frequency.MONTHLY && !days.isNullOrEmpty()
        return monthly && position.isMonthlyPosition() && ordinal == null
    }

    private fun limitsAreSupported(values: Map<String, String>): Boolean {
        val countFits = count == null || (count in 1..Recurrence.MAX_COUNT && values["UNTIL"] == null)
        val weekStartsOnMonday = values["WKST"]?.let { it == "MO" } ?: true
        return countFits && weekStartsOnMonday
    }

    /** Whether the edited [occurrence] really falls where the monthly rule says. */
    fun fits(occurrence: LocalDate): Boolean {
        val ordinalFits =
            ordinal?.let { days?.singleOrNull() == occurrence.dayOfWeek && isOrdinalWeekday(occurrence, it) } ?: true
        val positionFits = bySetPosition?.let { isSetPositionDay(occurrence, days.orEmpty(), it) } ?: true
        return ordinalFits && positionFits
    }

    fun toRecurrence(
        until: LocalDate?,
        occurrence: LocalDate,
    ): Recurrence =
        Recurrence(
            frequency = frequency,
            interval = interval,
            days =
                when (frequency) {
                    Frequency.WEEKLY -> days ?: setOf(occurrence.dayOfWeek)
                    Frequency.MONTHLY -> days.orEmpty()
                    else -> emptySet()
                },
            until = until,
            count = count,
            weekdayOrdinal = ordinal,
            bySetPosition = bySetPosition,
        )
}
