package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** What the quick card is about. */
internal sealed interface QuickTarget {
    /** Something new at [start], [minutes] long. */
    data class New(
        val start: LocalDateTime,
        val minutes: Int,
    ) : QuickTarget

    data class Event(
        val id: String,
        /** The day of the occurrence touched, for a series. */
        val occurrence: LocalDate,
    ) : QuickTarget

    data class Google(
        val id: String,
    ) : QuickTarget

    data class Task(
        val id: String,
    ) : QuickTarget
}

internal enum class QuickType {
    TASK,
    EVENT,
    BLOCK,

    /** A trip from one saved place to another (asked by Matteo, 2026-12-15). */
    TRIP,
}

/** The values on the card. */
internal data class QuickDraft(
    val type: QuickType,
    val title: String,
    /** Null only for a task not planned for any day. */
    val day: LocalDate?,
    /** Null for all day. */
    val minute: Int?,
    val minutes: Int,
    val kind: TaskKindChoice = TaskKindChoice.NORMAL,
    /** The Google calendar the event is in; null for the app's own. */
    val calendarId: String? = null,
    val color: Int = 0,
    val labelId: String? = null,
    /** The name of the place; blank for none. For a trip, where it goes. */
    val place: String = "",
    /** For a trip, the saved place it leaves from. */
    val from: String = "",
    /** False for one occurrence of a Google series, which cannot change calendar alone. */
    val movable: Boolean = true,
)

/**
 * What was on the card, at the day, time and length of [read]. The kind follows too for something that
 * exists ([withKind]): resizing a task gives it a duration.
 */
internal fun QuickDraft.timedLike(read: QuickDraft, withKind: Boolean): QuickDraft =
    copy(day = read.day, minute = read.minute, minutes = read.minutes, kind = if (withKind) read.kind else kind)

/** The items the card handles; everything else opens its own page as before. */
internal fun CalendarItem.quickTarget(): QuickTarget? =
    when (val ref = ref) {
        is ItemRef.Event -> QuickTarget.Event(ref.id, ref.occurrence)
        is ItemRef.Google -> QuickTarget.Google(ref.id).takeIf { editable }
        is ItemRef.Task -> QuickTarget.Task(ref.id).takeIf { type == ItemType.PLANNED_TASK && !done }
        else -> null
    }
