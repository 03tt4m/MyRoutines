package it.matteopinna.myroutines.feature.calendar.presentation

/** What the editor opens: an existing event at one of its occurrences, or a new one at a given time. */
internal data class EditorTarget(
    val eventId: String,
    val occurrence: String,
    val newStart: String,
) {
    fun encode(): String = "$eventId|$occurrence|$newStart"

    /** Local id of the Google event to open, when the target is one. */
    val googleEventId: String? get() = eventId.removePrefix(GOOGLE_PREFIX).takeIf { eventId.startsWith(GOOGLE_PREFIX) }

    /** Google calendar of a new Google event, when the target is one. */
    val googleNewCalendar: String? get() =
        eventId.removePrefix(GOOGLE_NEW_PREFIX).takeIf {
            eventId.startsWith(GOOGLE_NEW_PREFIX)
        }

    val isGoogle: Boolean get() = googleEventId != null || googleNewCalendar != null

    companion object {
        private const val GOOGLE_PREFIX = "google:"
        private const val GOOGLE_NEW_PREFIX = "google-new:"

        fun google(id: String) = EditorTarget(GOOGLE_PREFIX + id, "", "")

        fun newGoogle(calendarId: String, start: String) = EditorTarget(GOOGLE_NEW_PREFIX + calendarId, "", start)

        fun decode(value: String): EditorTarget {
            val parts = value.split('|')
            return EditorTarget(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" })
        }
    }
}

internal enum class PendingAction { SAVE, DELETE }
