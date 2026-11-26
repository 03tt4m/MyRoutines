package it.matteopinna.myroutines.notifications.platform

import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import kotlin.time.Instant

data class DesktopToast(
    val title: String,
    val text: String,
)

/**
 * Windows: a tray toast with a chime. The process stays in the tray, so the supervisor's own wait
 * replaces an alarm. Silent reminders go only to the center. Toasts have no buttons: actions are in
 * the center.
 */
class DesktopNotificationPoster : NotificationPoster {
    private val toastEvents =
        MutableSharedFlow<DesktopToast>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val toasts: SharedFlow<DesktopToast> = toastEvents

    override suspend fun post(entries: List<NotificationEntry>) {
        val loud = entries.filterNot { it.silent }
        if (loud.isEmpty()) return
        // Several at once (the PC woke up): one toast says how many, so the tray is not flooded.
        val toast =
            if (loud.size == 1) {
                DesktopToast(loud[0].title, loud[0].body)
            } else {
                DesktopToast("${loud.size} promemoria", loud.joinToString(", ") { it.title })
            }
        toastEvents.emit(toast)
        withContext(Dispatchers.IO) { Chime.play() }
    }

    override suspend fun cancel(id: String) = Unit

    override fun scheduleWake(at: Instant?) = Unit
}
