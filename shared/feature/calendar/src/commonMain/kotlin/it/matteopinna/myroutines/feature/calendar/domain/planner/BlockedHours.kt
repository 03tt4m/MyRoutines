package it.matteopinna.myroutines.feature.calendar.domain.planner

private const val DAY_MINUTES = 24 * 60

/** Times of a day the Planner proposes nothing in, such as lunch or the night. The user may still use them. */
object BlockedHours {
    /** A range that crosses midnight, such as 23:00-07:00, becomes the two parts of the same day. */
    fun of(start: Int, end: Int): List<IntRange> =
        when {
            start == end -> emptyList()
            start < end -> listOf(start..end)
            else -> listOfNotNull((0..end).takeIf { end > 0 }, start..DAY_MINUTES)
        }

    /** A name, when there is one, follows the range after a tilde: "720-840~Pausa pranzo". */
    fun encode(ranges: List<IntRange>, names: Map<IntRange, String> = emptyMap()): String =
        ranges.sortedBy { it.first }.joinToString(",") { range ->
            val name = names[range]?.let(::cleanName).orEmpty()
            "${range.first}-${range.last}" + if (name.isEmpty()) "" else "~$name"
        }

    private fun cleanName(name: String): String = name.replace(Regex("[,~]"), " ").trim()

    /** What cannot be read is left out. */
    fun decode(value: String?): List<IntRange> =
        value
            .orEmpty()
            .split(',')
            .mapNotNull { part ->
                val ends = part.substringBefore('~').split('-').mapNotNull(String::toIntOrNull)
                val range = if (ends.size == 2) ends[0]..ends[1] else return@mapNotNull null
                range.takeIf { it.first in 0 until it.last && it.last <= DAY_MINUTES }
            }

    /** The names given to the ranges of [value]; a range without one is not in the map. */
    fun decodeNames(value: String?): Map<IntRange, String> =
        value
            .orEmpty()
            .split(',')
            .mapNotNull { part ->
                val name = part.substringAfter('~', "").trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val range = decode(part).firstOrNull() ?: return@mapNotNull null
                range to name
            }.toMap()
}

/** Which days a blocked time applies to. */
enum class BlockedScope {
    THIS_DAY,
    THIS_WEEKDAY,
    EVERY_DAY,
}

/** An open task that waits for others, with their titles. */
data class WaitingTask(
    val id: String,
    val title: String,
    val blockers: List<String>,
)
