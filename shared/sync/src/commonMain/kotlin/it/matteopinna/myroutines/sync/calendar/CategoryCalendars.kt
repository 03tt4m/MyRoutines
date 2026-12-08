package it.matteopinna.myroutines.sync.calendar

/** Which Google calendar receives the copies of each category (ADR 0046); a category not listed uses the default. */
internal object CategoryCalendars {
    fun decode(stored: String?): Map<String, String> =
        stored
            .orEmpty()
            .lines()
            .mapNotNull { line ->
                val category = line.substringBefore('=', "")
                val calendar = line.substringAfter('=', "")
                if (category.isBlank() || calendar.isBlank()) null else category to calendar
            }.toMap()

    fun encode(map: Map<String, String>): String =
        map.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" }

    /** The destination of an item with [categoryIds]: a chosen calendar this device can write, or [default]. */
    fun destination(
        map: Map<String, String>,
        categoryIds: Set<String>,
        default: String,
        writable: Set<String>,
    ): String = categoryIds.sorted().firstNotNullOfOrNull { id -> map[id]?.takeIf { it in writable } } ?: default
}
