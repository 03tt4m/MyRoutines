package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What the user can do with a notification, from the system notification or from the center. */
class NotificationActions(
    private val center: NotificationCenter,
    private val engine: ReminderEngine,
    private val poster: NotificationPoster,
    private val links: NotificationLinks,
    private val settings: ReminderSettings,
    private val clock: Clock,
) {
    /** Completes the task the notification is about. */
    suspend fun complete(id: String): Outcome<Unit> {
        val entry = center.find(id) ?: return Outcome.Success(Unit)
        val taskId = entry.targetId
        if (entry.link == LinkTarget.TASK && taskId != null) {
            engine.source(ReminderTargetType.TASK)?.complete(taskId)
        }
        poster.cancel(id)
        return center.markCompleted(id)
    }

    /** Shows it again later: after the chosen minutes, or the default snooze. */
    suspend fun snooze(id: String, minutes: Int? = null): Outcome<Unit> {
        val length = minutes ?: settings.current().snoozeMinutes
        return snoozeUntil(id, clock.now() + length.minutes)
    }

    suspend fun snoozeUntil(id: String, until: Instant): Outcome<Unit> {
        poster.cancel(id)
        return center.snooze(id, until)
    }

    /** Marks it read and asks the shell to show the item. */
    suspend fun open(id: String) {
        val entry = center.find(id) ?: return links.open(OpenRequest(null, null))
        poster.cancel(id)
        center.markRead(id)
        links.open(OpenRequest(entry.link, entry.targetId))
    }

    suspend fun markRead(id: String): Outcome<Unit> {
        poster.cancel(id)
        return center.markRead(id)
    }

    suspend fun delete(id: String): Outcome<Unit> {
        poster.cancel(id)
        return center.delete(id)
    }
}
