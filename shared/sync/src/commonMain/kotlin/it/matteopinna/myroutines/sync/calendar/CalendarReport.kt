package it.matteopinna.myroutines.sync.calendar

/** What one pass did, for the settings page. */
data class CalendarReport(
    val downloaded: Int,
    val uploaded: Int,
    val conflicts: Int,
    /** Copies of internal events written to or removed from Google (step 22e). */
    val copied: Int = 0,
    val copyRefused: Int = 0,
    /** Which copies Google refused (400, 403) and why, as «key: status» (E-A2-4). */
    val copyRefusals: List<String> = emptyList(),
)

/** Why a local version was set aside (stored with it in google_event.conflict). */
enum class ConflictReason { EDITED_ON_GOOGLE, DELETED_ON_GOOGLE, REFUSED_BY_GOOGLE }
