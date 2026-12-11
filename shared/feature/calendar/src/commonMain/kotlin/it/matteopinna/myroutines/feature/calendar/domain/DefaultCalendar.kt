package it.matteopinna.myroutines.feature.calendar.domain

private const val LOCAL = "local"

/** The calendar new events go to, as chosen in the settings. */
sealed interface DefaultCalendar {
    /** Nothing chosen: the main calendar of the Google account. */
    data object Primary : DefaultCalendar

    /** The app's own calendar. */
    data object Local : DefaultCalendar

    data class Google(
        val id: String,
    ) : DefaultCalendar

    /**
     * The Google calendar for a new event; null for the app's own. A chosen calendar the app may no longer
     * write to gives way to the main one.
     */
    fun calendarId(writable: List<GoogleCalendarRef>): String? {
        val primary = writable.firstOrNull { it.primary }?.id
        return when (this) {
            Primary -> primary
            Local -> null
            is Google -> id.takeIf { chosen -> writable.any { it.id == chosen } } ?: primary
        }
    }

    fun toStorage(): String =
        when (this) {
            Primary -> ""
            Local -> LOCAL
            is Google -> id
        }

    companion object {
        fun fromStorage(value: String?): DefaultCalendar =
            when (value) {
                null, "" -> Primary
                LOCAL -> Local
                else -> Google(value)
            }
    }
}
