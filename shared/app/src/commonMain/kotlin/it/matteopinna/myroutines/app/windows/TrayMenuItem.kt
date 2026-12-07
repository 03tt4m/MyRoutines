package it.matteopinna.myroutines.app.windows

private const val SEPARATOR = ","

/** The tray menu entries the user may leave out; "open" and "exit" are always there. */
enum class TrayMenuItem {
    CAPTURE,

    /** Starts a stopwatch, or controls the running timer. */
    TIMER,
    FOCUS,
    TODAY,
    PLANNER,
    MINI_TODAY,
    MINI_FULL,
    ;

    companion object {
        /** Nothing stored means every entry; unknown names, from another version, are dropped. */
        fun decode(stored: String?): Set<TrayMenuItem> {
            if (stored == null) return entries.toSet()
            val names = stored.split(SEPARATOR).toSet()
            return entries.filterTo(mutableSetOf()) { it.name in names }
        }

        fun encode(items: Set<TrayMenuItem>): String = items.joinToString(SEPARATOR) { it.name }
    }
}
