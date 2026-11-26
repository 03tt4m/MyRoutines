package it.matteopinna.myroutines.notifications.domain

import kotlin.time.Instant

/** One time a reminder rings: the reminder, the anchor it counts from and the instant. */
data class DueReminder(
    val reminder: Reminder,
    val occurrence: AnchorOccurrence,
    val dueAt: Instant,
) {
    /** Same reminder, same instant: the same notification, however many times the engine wakes up. */
    val key: String get() = "${reminder.id}@${dueAt.toEpochMilliseconds()}"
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
            byAnchor[Triple(reminder.target.type, reminder.target.id, reminder.spec.anchor)].orEmpty().map {
                DueReminder(reminder, it, reminder.spec.dueAt(it, defaultMinute))
            }
        }.sortedBy { it.dueAt }
}
