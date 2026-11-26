package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

/** The system side of a notification: Android notifications, Windows tray toasts. */
interface NotificationPoster {
    suspend fun post(entries: List<NotificationEntry>)

    suspend fun cancel(id: String)

    /**
     * Wakes the engine at [at] even if the process is gone (Android exact alarm). Where the process
     * stays alive, as on Windows in the tray, the supervisor's own wait is enough.
     */
    fun scheduleWake(at: Instant?)
}

/** Where the app should go after a tap on a notification; null [target] opens the center. */
data class OpenRequest(
    val target: LinkTarget?,
    val id: String?,
)

/** Hands taps on notifications to the shell, which knows the screens. */
class NotificationLinks {
    private val pending = MutableStateFlow<OpenRequest?>(null)
    val requests: StateFlow<OpenRequest?> = pending

    fun open(request: OpenRequest) {
        pending.value = request
    }

    fun handled() {
        pending.value = null
    }
}
