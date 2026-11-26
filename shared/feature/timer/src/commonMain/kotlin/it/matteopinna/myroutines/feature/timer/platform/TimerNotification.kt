package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import kotlin.time.Instant

/** A reached target also lands in the notification center, so it is not lost with the system toast. */
internal fun timerNotification(title: String, text: String, at: Instant) =
    NewNotification(
        kind = NotificationKind.TIMER,
        title = title,
        body = text,
        dueAt = at,
        link = LinkTarget.TIMER,
        targetId = null,
        silent = false,
    )
