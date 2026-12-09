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

    /** A name, when there is one, follows the range after a tilde, and a place after an at sign: "720-840~Pausa@Casa". */
    fun encode(
        ranges: List<IntRange>,
        names: Map<IntRange, String> = emptyMap(),
        locations: Map<IntRange, String> = emptyMap(),
    ): String =
        ranges.sortedBy { it.first }.joinToString(",") { range ->
            val name = names[range]?.let(::cleanName).orEmpty()
            val place = locations[range]?.let(::cleanName).orEmpty()
            "${range.first}-${range.last}" +
                if (name.isEmpty() && place.isEmpty()) "" else "~$name" + if (place.isEmpty()) "" else "@$place"
        }

    private fun cleanName(name: String): String = name.replace(Regex("[,~@]"), " ").trim()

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
        decodeAll(value).filter { it.name.isNotEmpty() }.associate { it.range to it.name }

    /** The places given to the ranges of [value]; a range without one is not in the map. */
    fun decodeLocations(value: String?): Map<IntRange, String> =
        decodeAll(value).filter { it.location.isNotEmpty() }.associate { it.range to it.location }

    /** Ranges with their name and place. */
    fun decodeAll(value: String?): List<ReservedTime> =
        value
            .orEmpty()
            .split(',')
            .mapNotNull { part ->
                val range = decode(part).firstOrNull() ?: return@mapNotNull null
                val label = part.substringAfter('~', "")
                ReservedTime(range, label.substringBefore('@').trim(), label.substringAfter('@', "").trim())
            }
}

/** A time the Planner keeps free, such as lunch, with what the user called it and where it is. */
data class ReservedTime(
    val range: IntRange,
    val name: String = "",
    val location: String = "",
)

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
