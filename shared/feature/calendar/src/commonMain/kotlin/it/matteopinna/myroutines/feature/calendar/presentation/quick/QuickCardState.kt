package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

private const val NEW_MINUTES = 60
private const val SECONDS = 60

/** What the dialog and the side panel draw and can do. */
internal class QuickCardState(
    val draft: QuickDraft,
    val creating: Boolean,
    val onSave: () -> Unit,
    val onMore: () -> Unit,
    val onClose: () -> Unit,
    val onUnschedule: (() -> Unit)? = null,
    /** "Tragitto dopo": a trip from its place when it ends. */
    val onTripAfter: (() -> Unit)? = null,
    /** Deletes the task itself, not just its time. */
    val onDelete: (() -> Unit)? = null,
)

/** A tap on a free slot proposes an hour; a dragged range keeps its length. */
internal fun newTarget(start: LocalDateTime, end: LocalDateTime?): QuickTarget.New {
    val length =
        if (end == null || end.date != start.date) {
            NEW_MINUTES
        } else {
            end.time.minuteOfDay() - start.time.minuteOfDay()
        }
    return QuickTarget.New(start, length)
}

/** Something with a place and a time can be left with a trip, unless it is a trip itself. */
internal fun QuickDraft.canLeaveFrom(): Boolean = type != QuickType.TRIP && place.isNotBlank() && minute != null

/** When what is on the card ends, in wall-clock time. */
internal fun QuickDraft.endsAt(): LocalDateTime? {
    val start = minute ?: return null
    val midnight = (day ?: return null).atStartOfDayIn(TimeZone.UTC)
    return (midnight + (start + minutes).minutes).toLocalDateTime(TimeZone.UTC)
}

/** Where the day has the user when [draft] starts: the place of the last thing that ended by then. */
internal fun placeAt(items: List<CalendarItem>, draft: QuickDraft): String? {
    val start =
        LocalDateTime(
            draft.day ?: return null,
            LocalTime.fromSecondOfDay((draft.minute ?: return null) * SECONDS),
        )
    return items
        .filter { !it.allDay && it.end <= start && it.location.isNotBlank() }
        .maxByOrNull { it.end }
        ?.location
}
