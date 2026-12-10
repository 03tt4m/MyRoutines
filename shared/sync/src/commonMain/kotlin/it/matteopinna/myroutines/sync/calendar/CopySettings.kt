package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.plus

/** A device that may copy, as the election sees it. */
internal data class CopyDevice(
    val id: String,
    val ready: Boolean,
    val seenAt: Long,
    val createdAt: Long,
)

/** Who copies (ADR 0008, step 22e): one device at a time, the primary first and the others in cascade. */
internal object CopyElection {
    /**
     * The first device of [order] that is ready and was seen within [timeoutMs]; devices missing from the order
     * come after it, oldest first. Null when none qualifies.
     */
    fun copier(order: List<String>, devices: List<CopyDevice>, now: Long, timeoutMs: Long): String? {
        val byId = devices.associateBy { it.id }
        val ranked = order.mapNotNull { byId[it] } + devices.filter { it.id !in order }.sortedBy { it.createdAt }
        return ranked.firstOrNull { it.ready && now - it.seenAt <= timeoutMs }?.id
    }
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

    /** Calendar of the events of the short tasks with a time; empty = off. */
    const val TASK_CALENDAR = "google_calendar.task_calendar"

    /** Put before the task's title; absent = [DEFAULT_TASK_PREFIX]. */
    const val TASK_PREFIX = "google_calendar.task_prefix"

    /** Google colorId, or "label:<id>" for a label of that calendar; empty = the calendar's colour. */
    const val TASK_COLOR = "google_calendar.task_color"
    const val DEFAULT_TASK_PREFIX = "Attività: "

    /** See [CategoryCalendars]. */
    const val CATEGORY_CALENDARS = "google_calendar.category_map"

    /** Calendar chosen for single events and tasks: wins over the category (ADR 0046). */
    const val ITEM_CALENDARS = "google_calendar.item_map"

    /** Device ids, comma separated: the first is the primary. */
    const val ORDER = "google_calendar.copy_order"
    const val TIMEOUT_HOURS = "google_calendar.copy_timeout_hours"

    /** "1" while the copies are being removed from Google after the user asked to. */
    const val CLEANUP = "google_calendar.copy_cleanup"

    const val DEFAULT_TIMEOUT_HOURS = 24
    val keys =
        setOf(CALENDAR, BLOCKS, ROUTINES, RULES, CATEGORY_CALENDARS, ITEM_CALENDARS, ORDER, TIMEOUT_HOURS, CLEANUP) +
            setOf(TRAVEL_CALENDAR, TRAVEL_COLOR, TASK_CALENDAR, TASK_PREFIX, TASK_COLOR)
}

/** What one copy pass did. */
internal data class CopyReport(
    val copied: Int = 0,
    val removed: Int = 0,
    val refused: Int = 0,
)

internal operator fun CopyReport.plus(other: CopyReport) =
    CopyReport(copied + other.copied, removed + other.removed, refused + other.refused)
