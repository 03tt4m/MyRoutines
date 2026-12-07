package it.matteopinna.myroutines.notifications.platform

import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.hidden_notification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

private const val APP_NAME = "MyRoutines"

data class DesktopToast(
    val title: String,
    val text: String,
)

/**
 * Windows: a tray toast with a chime. The process stays in the tray, so the supervisor's own wait
 * replaces an alarm. Silent reminders go only to the center. Toasts have no buttons: actions are in
 * the center.
 */
class DesktopNotificationPoster(
    private val privacy: LockScreenPrivacy,
) : NotificationPoster {
    private val toastEvents =
        MutableSharedFlow<DesktopToast>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val toasts: SharedFlow<DesktopToast> = toastEvents

    override suspend fun post(entries: List<NotificationEntry>) {
        val loud = entries.filterNot { it.silent }
        if (loud.isEmpty()) return
        // Several at once (the PC woke up): one toast says how many, so the tray is not flooded.
        val toast =
            if (privacy.hideContent()) {
                DesktopToast(APP_NAME, getString(Res.string.hidden_notification))
            } else if (loud.size == 1) {
                DesktopToast(loud[0].title, loud[0].body)
            } else {
                DesktopToast(severalTitle(loud.size), loud.joinToString(", ") { it.title })
            }
        toastEvents.emit(toast)
        withContext(Dispatchers.IO) { Chime.play() }
    }

    private fun severalTitle(count: Int): String =
        AppLanguage.current().pick("$count promemoria", "$count reminders", "$count recordatorios")

    override suspend fun cancel(id: String) = Unit

    override fun scheduleWake(at: Instant?) = Unit
}
