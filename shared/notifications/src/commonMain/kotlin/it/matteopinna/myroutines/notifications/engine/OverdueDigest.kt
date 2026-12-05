package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.data.OverdueNotificationMode
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The daily overdue reminder, when its time fell within a pass. Its occurrence key prevents duplicates;
 * with nothing late, nothing arrives.
 */
internal class OverdueDigest(
    private val overdue: OverdueSource?,
) {
    suspend fun notifications(
        since: Instant,
        now: Instant,
        minute: Int?,
        mode: OverdueNotificationMode,
        zone: TimeZone,
        quietNow: Boolean,
    ): List<NewNotification> {
        val source = overdue ?: return emptyList()
        if (minute == null) return emptyList()
        val today = now.toLocalDateTime(zone).date
        val at = today.atTime(timeOfDay(minute)).toInstant(zone)
        if (at <= since || at > now) return emptyList()
        val tasks = source.overdueTasks(today).distinctBy { it.id }
        if (tasks.isEmpty()) return emptyList()
        val silent = quietNow || now - at > LATE
        return when (mode) {
            OverdueNotificationMode.SUMMARY -> {
                listOf(
                    NewNotification(
                        kind = NotificationKind.REMINDER,
                        title = ReminderLabels.overdueTitle(tasks.size),
                        body = ReminderLabels.overdueBody(tasks.map { it.title }),
                        dueAt = at,
                        link = LinkTarget.TASK,
                        targetId = null,
                        silent = silent,
                        occurrenceKey = "overdue@$today",
                    ),
                )
            }

            OverdueNotificationMode.INDIVIDUAL -> {
                tasks.map { task ->
                    NewNotification(
                        kind = NotificationKind.REMINDER,
                        title = task.title,
                        body = ReminderLabels.overdueTaskBody(task, today),
                        dueAt = at,
                        link = LinkTarget.TASK,
                        targetId = task.id,
                        silent = silent,
                        occurrenceKey = "overdue@${task.id}@$today",
                    )
                }
            }
        }
    }

    fun nextAt(now: Instant, minute: Int, zone: TimeZone): Instant {
        val today = now.toLocalDateTime(zone).date
        val at = today.atTime(timeOfDay(minute)).toInstant(zone)
        return if (at > now) at else today.plus(1, DateTimeUnit.DAY).atTime(timeOfDay(minute)).toInstant(zone)
    }
}
