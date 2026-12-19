package it.matteopinna.myroutines.sync.calendar

/** A device that may copy, as the election sees it. */
internal data class CopyDevice(
    val id: String,
    val ready: Boolean,
    val seenAt: Long,
    val createdAt: Long,
    val excluded: Boolean = false,
)

/** Who copies (ADR 0008, step 22e): one ready device at a time, selected automatically. */
internal object CopyElection {
    /**
     * The oldest ready device seen within [timeoutMs]. The id breaks ties so every device makes the same choice.
     * Null when none qualifies.
     */
    fun copier(devices: List<CopyDevice>, now: Long, timeoutMs: Long): String? =
        devices
            .filter { it.ready && !it.excluded && now - it.seenAt <= timeoutMs }
            .minWithOrNull(compareBy<CopyDevice>({ it.createdAt }, { it.id }))
            ?.id
}

/** Settings of the copy, shared by every device of the account. */
object CopySettings {
    /** Google id of the destination calendar; empty = copy off. */
    const val CALENDAR = "google_calendar.copy_calendar"
    const val BLOCKS = "google_calendar.copy_blocks"
    const val ROUTINES = "google_calendar.copy_routines"
    const val RULES = "google_calendar.copy_rules"

    /** Calendar of the trips; empty = the same as the rest. */
    const val TRAVEL_CALENDAR = "google_calendar.travel_calendar"

    /** Google colorId of the trips; empty = the calendar's colour. */
    const val TRAVEL_COLOR = "google_calendar.travel_color"

    /** Default calendar for scheduled tasks and series; empty = use [CALENDAR]. */
    const val TASK_CALENDAR = "google_calendar.task_calendar"

    /** Put before the title of every task copied to Calendar; empty = nothing (decision 9a, off by default). */
    const val TASK_PREFIX = "google_calendar.task_prefix"

    /** Google colorId of the task copies without a project colour; empty = their category's or the calendar's. */
    const val TASK_COLOR = "google_calendar.task_color"

    /** What the prefix becomes when the user turns it on. */
    const val DEFAULT_TASK_PREFIX = "Attività: "

    /** See [CategoryCalendars]. */
    const val CATEGORY_CALENDARS = "google_calendar.category_map"

    /** Calendar chosen for single events and tasks: wins over the category (ADR 0046). */
    const val ITEM_CALENDARS = "google_calendar.item_map"

    const val TIMEOUT_HOURS = "google_calendar.copy_timeout_hours"

    /** "1" while the copies are being removed from Google after the user asked to. */
    const val CLEANUP = "google_calendar.copy_cleanup"

    const val DEFAULT_TIMEOUT_HOURS = 24
    val keys =
        setOf(CALENDAR, BLOCKS, ROUTINES, RULES, CATEGORY_CALENDARS, ITEM_CALENDARS, TIMEOUT_HOURS, CLEANUP) +
            setOf(TRAVEL_CALENDAR, TRAVEL_COLOR, TASK_CALENDAR, TASK_PREFIX, TASK_COLOR)
}

/** What one copy pass did. */
internal data class CopyReport(
    val copied: Int = 0,
    val removed: Int = 0,
    val refused: Int = 0,
    /** The copies Google refused and why, as «key: status», for the log (E-A2-4). */
    val refusals: List<String> = emptyList(),
)

internal operator fun CopyReport.plus(other: CopyReport) =
    CopyReport(copied + other.copied, removed + other.removed, refused + other.refused, refusals + other.refusals)
