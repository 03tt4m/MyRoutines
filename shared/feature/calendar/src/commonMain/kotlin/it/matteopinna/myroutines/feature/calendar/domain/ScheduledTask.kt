package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.feature.calendar.domain.planner.PlaceSpot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private const val MINUTES_PER_HOUR = 60

/** An open task the user gave a day to, with the length it takes when it has a time. */
data class ScheduledTask(
    val id: String,
    val title: String,
    val day: LocalDate,
    val minute: Int?,
    val length: Int,
    val deadline: HardDeadline? = null,
    /** Where it can be done from, its own place first. */
    val spots: List<PlaceSpot> = emptyList(),
    /** An occurrence of a series that skips what is missed: it stays fixed on its day and is closed at its end. */
    val skipsWhenMissed: Boolean = false,
) {
    /** The user's own day or time already ends after the hard deadline. */
    val endsAfterDeadline: Boolean
        get() = deadline?.isPassedBy(day, minute?.let { it + length } ?: 0) == true

    /** The same rule as Today's "To reschedule" (ADR 0046): an earlier day, or today once time and length are over. */
    fun needsRescheduling(now: LocalDateTime): Boolean {
        if (day != now.date) return day < now.date
        if (skipsWhenMissed) return false
        val start = minute ?: return false
        return start + length <= now.hour * MINUTES_PER_HOUR + now.minute
    }
}
