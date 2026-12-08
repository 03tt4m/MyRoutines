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
            return PastSchedule(
                until = date(parts[0]) ?: return null,
                days = daysFromBits(parts[1].toIntOrNull() ?: 0),
                unit = RepeatUnit.fromStorage(parts[2]),
                interval = parts[3].toIntOrNull() ?: 1,
                anchor = date(parts[4]),
            )
        }

        private fun date(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()
    }
}
