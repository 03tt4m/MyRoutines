package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.feature.timer.domain.AlertPoint
import it.matteopinna.myroutines.feature.timer.domain.PlanPosition
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.hidden_timer_alert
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
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

data class TimerAlert(
    val title: String,
    val text: String,
)

/** The desktop process stays alive in the tray, so an in-process wait is enough for the alert. */
class DesktopTimerSurface(
    private val clock: Clock,
    private val center: NotificationCenter,
    private val privacy: LockScreenPrivacy,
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
        if (session == null) return
        val points = session.alertPoints(clock.now())
        if (points.isEmpty()) return
        val minutes = session.target?.inWholeMinutes ?: 0L
        pendingAlert =
            scope.launch {
                for (point in points) {
                    val wait = point.at - clock.now()
                    if (wait.isPositive()) delay(wait)
                    ring(session, point, minutes)
                }
            }
    }

    /** A change of phase of a plan alerts but stays out of the notification center: only the end goes there. */
    private suspend fun ring(session: TimerSession, point: AlertPoint, minutes: Long) {
        chime(session.sound)
        val entering = point.entering
        val (headline, text) =
            if (entering != null) {
                TimerTexts.phaseAlert(PlanPosition(entering, session.plan?.rounds ?: 0, entering.duration, false))
            } else {
                TimerTexts.alert(session.kind, minutes, session.plan?.rounds ?: 0)
            }
        val alert = TimerAlert(if (session.title.isBlank()) headline else "$headline: ${session.title}", text)
        alertEvents.emit(if (privacy.hideContent()) hidden() else alert)
        if (entering == null) center.record(timerNotification(alert.title, alert.text, clock.now()))
    }

    private suspend fun hidden() = TimerAlert("MyRoutines", getString(Res.string.hidden_timer_alert))

    private fun chime(sound: SoundProfile) {
        when (sound) {
            SoundProfile.STANDARD -> Chime.play(Chime.Style.STANDARD)
            SoundProfile.SOFT -> Chime.play(Chime.Style.SOFT)
            SoundProfile.STRONG -> Chime.play(Chime.Style.STRONG)
            SoundProfile.VIBRATION, SoundProfile.SILENT -> Unit
        }
    }
}
