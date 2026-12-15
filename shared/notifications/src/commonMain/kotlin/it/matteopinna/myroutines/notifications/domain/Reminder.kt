package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What a reminder belongs to. The names are stored. */
enum class ReminderTargetType {
    TASK,
    EVENT,
    ROUTINE,
    ;

    companion object {
        fun fromStorage(value: String?): ReminderTargetType? = entries.firstOrNull { it.name == value }
    }
}

/** The moment of the item a reminder counts back from. */
enum class ReminderAnchor {
    /** Deadline of a task. */
    DUE,

    /** Day a task is planned for. */
    PLANNED,

    /** Start of an event or of a routine. */
    START,
    ;

    companion object {
        fun fromStorage(value: String): ReminderAnchor = entries.firstOrNull { it.name == value } ?: START
    }
}

data class ReminderTarget(
    val type: ReminderTargetType,
    val id: String,
)

/**
 * When to remind, relative to the anchor: [offsetMinutes] before it. An anchor without a time of day
 * (a deadline, an all-day event) is taken at [atMinute], so "the day before at 9:00" is 1440 and 540.
 * [important] reminders ring during quiet hours too.
 */
data class ReminderSpec(
    val anchor: ReminderAnchor,
    val offsetMinutes: Int,
    val atMinute: Int? = null,
    val important: Boolean = false,
    /** Rings again while unanswered; null rings once. */
    val repeat: ReminderRepeat? = null,
) {
    fun dueAt(occurrence: AnchorOccurrence, defaultMinute: Int): Instant {
        val time = occurrence.time ?: timeOfDay(atMinute ?: defaultMinute)
        return LocalDateTime(occurrence.date, time).toInstant(occurrence.zone) - offsetMinutes.minutes
    }

    companion object {
        const val MAX_OFFSET_MINUTES = 7 * 24 * 60
    }
}

data class Reminder(
    val id: String,
    val target: ReminderTarget,
    val spec: ReminderSpec,
)

/** One concrete anchor of an item: the deadline of a task, one occurrence of a series. */
data class AnchorOccurrence(
    val targetId: String,
    val anchor: ReminderAnchor,
    val date: LocalDate,
    val time: LocalTime?,
    val zone: TimeZone,
    val title: String,
    /** When the item is over (an event's end): its reminders are taken back from then on. Null when it has no end. */
    val endsAt: Instant? = null,
)

fun timeOfDay(minute: Int): LocalTime =
    LocalTime(
        minute.coerceIn(0, MINUTES_PER_DAY - 1) / MINUTES_PER_HOUR,
        minute.coerceIn(0, MINUTES_PER_DAY - 1) % MINUTES_PER_HOUR,
    )

/**
 * Adapts a reminder to an anchor that gained or lost its time of day: without a time the offset becomes
 * whole days, with a time the time of day is dropped.
 */
fun ReminderSpec.fitTo(timed: Boolean): ReminderSpec =
    if (timed) {
        copy(atMinute = null)
    } else {
        copy(offsetMinutes = offsetMinutes / MINUTES_PER_DAY * MINUTES_PER_DAY)
    }
