package it.matteopinna.myroutines.feature.tasks.presentation.today

import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.component.TimelineSlot

/** Length assumed for an entry that does not say when it ends. */
private const val DEFAULT_LENGTH = 30

/** What is planned at this minute, and what comes next when nothing is. */
internal data class NowSchedule(
    val current: List<SlotSummary>,
    val next: SlotSummary?,
)

internal fun nowSchedule(slots: List<TimelineSlot>, nowMinute: Int): NowSchedule {
    val timed = slots.mapNotNull { it.summary }.filter { it.startMinute != null }.sortedBy { it.startMinute }
    val current =
        timed.filter {
            val start = it.startMinute ?: return@filter false
            nowMinute >= start && nowMinute < (it.endMinute ?: (start + DEFAULT_LENGTH))
        }
    return NowSchedule(current, timed.firstOrNull { (it.startMinute ?: 0) > nowMinute })
}

/** Where the "now" line goes in a sorted schedule: after every entry already started and the all day ones. */
internal fun nowLineIndex(slots: List<TimelineSlot>, nowMinute: Int): Int = slots.count { it.sortKey <= nowMinute }
