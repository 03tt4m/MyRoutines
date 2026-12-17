package it.matteopinna.myroutines.notifications.domain

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** One time a reminder rings: the reminder, the anchor it counts from and the instant. */
data class DueReminder(
    val reminder: Reminder,
    val occurrence: AnchorOccurrence,
    val dueAt: Instant,
    /** 0 for the reminder itself, then 1, 2... for its repetitions. */
    val repetition: Int = 0,
    /** When the reminder itself was due: with the id it names the chain of repetitions. */
    val firstDueAt: Instant = dueAt,
) {
    /** The chain this ring belongs to; also the key of its first ring. */
    val chain: String get() = "${reminder.id}@${firstDueAt.toEpochMilliseconds()}"

    /** Same reminder, same instant: the same notification, however many times the engine wakes up. */
    val key: String get() = if (repetition == 0) chain else "$chain#$repetition"

    val important: Boolean
        get() {
            val repeat = reminder.spec.repeat
            return reminder.spec.important || (repeat?.escalate == true && repetition == repeat.times)
        }

    /** This ring and the repetitions the reminder asks for. */
    fun withRepetitions(): List<DueReminder> {
        val repeat = reminder.spec.repeat ?: return listOf(this)
        return listOf(this) +
            (1..repeat.times).map { copy(dueAt = firstDueAt + (it * repeat.everyMinutes).minutes, repetition = it) }
    }
}

/** Pairs every reminder with the occurrences of its item and anchor, in time order. */
fun schedule(
    reminders: List<Reminder>,
    occurrences: Map<ReminderTargetType, List<AnchorOccurrence>>,
    defaultMinute: Int,
): List<DueReminder> {
    val byAnchor =
        occurrences
            .flatMap { (type, list) -> list.map { Triple(type, it.targetId, it.anchor) to it } }
            .groupBy({ it.first }, { it.second })
    return reminders
        .flatMap { reminder ->
            byAnchor[Triple(reminder.target.type, reminder.target.id, reminder.spec.anchor)]
                .orEmpty()
                .map {
                    DueReminder(reminder, it, reminder.spec.dueAt(it, defaultMinute))
                }.flatMap(DueReminder::withRepetitions)
        }.withoutDoubles()
        .sortedBy { it.dueAt }
}
