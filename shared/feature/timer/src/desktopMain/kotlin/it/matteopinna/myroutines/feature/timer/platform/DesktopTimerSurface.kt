package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.platform.Chime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

data class TimerAlert(
    val title: String,
    val text: String,
)

/** The desktop process stays alive in the tray, so an in-process wait is enough for the alert. */
class DesktopTimerSurface(
    private val clock: Clock,
    private val center: NotificationCenter,
) : TimerSurface {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeState = MutableStateFlow<TimerSession?>(null)
    private val alertEvents =
        MutableSharedFlow<TimerAlert>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private var pendingAlert: Job? = null

    val active: StateFlow<TimerSession?> = activeState
    val alerts: SharedFlow<TimerAlert> = alertEvents

    override suspend fun show(session: TimerSession?) {
        activeState.value = session
        pendingAlert?.cancel()
        val targetAt = session?.targetAt() ?: return
        val wait = targetAt - clock.now()
        if (!wait.isPositive()) return
        val minutes = session.target?.inWholeMinutes ?: 0L
        pendingAlert =
            scope.launch {
                delay(wait)
                Chime.play()
                val (headline, text) = TimerTexts.alert(session.kind, minutes)
                val alert = TimerAlert(if (session.title.isBlank()) headline else "$headline: ${session.title}", text)
                alertEvents.emit(alert)
                center.record(timerNotification(alert.title, alert.text, clock.now()))
            }
    }
}
