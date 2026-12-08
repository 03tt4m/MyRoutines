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

    /** Where an item goes: its own [chosen] calendar, then its category's, then [default]; only writable ones. */
    fun destination(
        map: Map<String, String>,
        categoryIds: Set<String>,
        default: String,
        writable: Set<String>,
        chosen: String? = null,
    ): String =
        chosen?.takeIf { it in writable }
            ?: categoryIds.sorted().firstNotNullOfOrNull { id -> map[id]?.takeIf { it in writable } }
            ?: default
}
