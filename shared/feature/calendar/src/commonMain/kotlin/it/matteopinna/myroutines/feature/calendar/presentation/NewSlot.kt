package it.matteopinna.myroutines.feature.calendar.presentation

import kotlinx.datetime.LocalDateTime

/**
 * The time of a new event as carried by an editor target: "start" or "start/end", both ISO date-times.
 * An end is there when the user dragged a range on the grid.
 */
internal data class NewSlot(
    val start: LocalDateTime,
    val end: LocalDateTime?,
) {
    fun encode(): String = if (end == null) start.toString() else "$start/$end"

    companion object {
        fun parse(text: String): NewSlot? {
            val parts = text.split('/')
            val start = parts.firstOrNull()?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() } ?: return null
            val end = parts.getOrNull(1)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
            return NewSlot(start, end?.takeIf { it > start })
        }
    }
}
