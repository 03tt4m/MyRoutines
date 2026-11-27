package it.matteopinna.myroutines.core.work

/**
 * Where a task can be done (spec §3 Context/energy). Shared by the tasks feature, which stores it, and
 * the Planner, which matches it against where the user is today (ADR 0002). The fixed list is the one
 * from the spec; the stored value is the name.
 */
enum class WorkContext {
    HOME,
    UNIVERSITY,
    GYM,
    LIBRARY,
    COMPUTER,
    PHONE,
    ONLINE,
    OFFLINE,
    ;

    companion object {
        fun fromStorage(value: String?): WorkContext? = entries.firstOrNull { it.name == value }

        /** Contexts saved as a comma-separated list of names; unknown names are skipped. */
        fun decodeSet(value: String?): Set<WorkContext> =
            value
                ?.split(',')
                ?.mapNotNullTo(mutableSetOf()) { fromStorage(it.trim()) }
                .orEmpty()

        fun encodeSet(contexts: Set<WorkContext>): String = entries.filter { it in contexts }.joinToString(",")
    }
}

/** How much energy a task takes, or how much the user has today (spec §3 Context/energy, §7). */
enum class Energy {
    LOW,
    MEDIUM,
    HIGH,
    ;

    companion object {
        fun fromStorage(value: String?): Energy? = entries.firstOrNull { it.name == value }
    }
}
