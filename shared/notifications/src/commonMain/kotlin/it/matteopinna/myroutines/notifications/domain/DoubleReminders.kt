package it.matteopinna.myroutines.notifications.domain

/**
 * One thing rings once. The same title on the same day can reach the engine twice: a task both due and planned
 * that day, or a task that also is an event. The reminders of the best of the two stay; the other loses the
 * automatic ones, and the hand-set ones only when they would ring at the very same instant.
 */
internal fun List<DueReminder>.withoutDoubles(): List<DueReminder> =
    groupBy {
        it.occurrence.title
            .trim()
            .lowercase() to it.occurrence.date
    }.values
        .flatMap { it.merged() }

private fun List<DueReminder>.merged(): List<DueReminder> {
    val items = groupBy { it.reminder.target to it.reminder.spec.anchor }.values.sortedWith(preference)
    val kept = mutableListOf<DueReminder>()
    items.forEach { rings ->
        kept +=
            rings.filter { ring ->
                val twins = kept.filter { it.isSameThingAs(ring) }
                twins.isEmpty() || (!ring.isAutomatic && twins.none { it.dueAt == ring.dueAt })
            }
    }
    return kept
}

/** Hand-set first, then the one that knows the time, then the event, then the deadline. */
private val preference: Comparator<List<DueReminder>> =
    compareBy(
        { rings -> rings.all { it.isAutomatic } },
        { rings -> rings.first().occurrence.time == null },
        { rings ->
            rings
                .first()
                .reminder.target.type != ReminderTargetType.EVENT
        },
        { rings ->
            rings
                .first()
                .reminder.spec.anchor
        },
        { rings ->
            rings
                .first()
                .reminder.target.id
        },
    )

private val DueReminder.isAutomatic: Boolean get() = reminder.id.startsWith(AUTO_REMINDER_PREFIX)

/** The same item, or a task and an event; two different times of the day are two different things. */
private fun DueReminder.isSameThingAs(other: DueReminder): Boolean {
    val mine = reminder.target
    val theirs = other.reminder.target
    val related =
        mine == theirs || setOf(mine.type, theirs.type) == setOf(ReminderTargetType.TASK, ReminderTargetType.EVENT)
    val time = occurrence.time
    val otherTime = other.occurrence.time
    return related && (time == null || otherTime == null || time == otherTime)
}
