package it.matteopinna.myroutines.core.routine

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** A rule the routine followed before [until]: days gone by keep it after a change of frequency. */
data class PastSchedule(
    val until: LocalDate,
    val days: Set<DayOfWeek>,
    val unit: RepeatUnit,
    val interval: Int,
    val anchor: LocalDate?,
) {
    fun isPlannedOn(date: LocalDate): Boolean = RoutineSchedule(days, unit, interval, anchor).isPlannedOn(date)

    internal fun stored(): String =
        listOf(until.toString(), days.toBits().toString(), unit.name, interval.toString(), anchor?.toString().orEmpty())
            .joinToString("|")

    internal companion object {
        private const val FIELDS = 5

        fun fromStorage(value: String): List<PastSchedule> = value.split(';').mapNotNull(::parse)

        private fun parse(entry: String): PastSchedule? {
            val parts = entry.split('|')
            if (parts.size != FIELDS) return null
            val (until, days, unit, interval, anchor) = parts
            return PastSchedule(
                until = date(until) ?: return null,
                days = daysFromBits(days.toIntOrNull() ?: 0),
                unit = RepeatUnit.fromStorage(unit),
                interval = interval.toIntOrNull() ?: 1,
                anchor = date(anchor),
            )
        }

        private fun date(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()
    }
}
