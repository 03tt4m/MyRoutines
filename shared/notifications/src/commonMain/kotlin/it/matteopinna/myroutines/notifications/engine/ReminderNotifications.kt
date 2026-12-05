package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.domain.DueReminder
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Past this, a notification arrives quietly: the phone was off, so it is news, not an alarm. */
internal val LATE = 15.minutes

/** The notification of a reminder whose time has come. */
internal fun DueReminder.toNotification(now: Instant, today: LocalDate, quietNow: Boolean): NewNotification {
    val item = this
    val important = item.reminder.spec.important
    return NewNotification(
        kind = NotificationKind.REMINDER,
        title = item.occurrence.title,
        body = ReminderLabels.body(item.reminder.target.type, item.occurrence, today),
        dueAt = item.dueAt,
        link =
            item.reminder.target.type
                .link(),
        targetId = item.reminder.target.id,
        silent = !important && (quietNow || now - item.dueAt > LATE),
        important = important,
        occurrenceKey = item.key,
        reminderId = item.reminder.id,
    )
}
