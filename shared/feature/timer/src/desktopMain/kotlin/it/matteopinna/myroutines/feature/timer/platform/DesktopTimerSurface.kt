package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.timer.domain.AlertPoint
import it.matteopinna.myroutines.feature.timer.domain.PlanPosition
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.hidden_timer_alert
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

data class TimerAlert(
    val title: String,
    val text: String,
)

/** The desktop process stays alive in the tray, so an in-process wait is enough for the alert. */
class DesktopTimerSurface(
    private val clock: Clock,
    private val center: NotificationCenter,
    private val privacy: LockScreenPrivacy,
    private val player: TimerSoundPlayer,
    private val volume: TimerVolume,
    private val outbox: SyncOutbox,
    private val timer: TimerRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : TimerSurface {
    private val activeState = MutableStateFlow<TimerSession?>(null)
    private val alertEvents =
        MutableSharedFlow<TimerAlert>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** One wait for each alert to come, by session and moment. */
    private val waits = mutableMapOf<Pair<String, Instant>, Wait>()

    private class Wait(
        val due: Instant,
        val job: Job,
    )

    val active: StateFlow<TimerSession?> = activeState
    val alerts: SharedFlow<TimerAlert> = alertEvents

    /**
     * The waits of a session that ended stay: a timer that ends by itself closes at the very moment of its alert,
     * and each wait asks then whether it still has to sound (E-A8-2, E-A8-3). A wait whose moment has come is never
     * cancelled.
     */
    override suspend fun show(session: TimerSession?) {
        activeState.value = session
        val now = clock.now()
        waits.values.removeAll { !it.job.isActive }
        if (session == null) return
        waits
            .filterKeys { it.first == session.id }
            .filterValues { it.due > now }
            .forEach { (key, wait) ->
                wait.job.cancel()
                waits.remove(key)
            }
        val minutes = session.target?.inWholeMinutes ?: 0L
        // The device that does not sound the alerts only backs the other one up, a little later.
        val backup = if (session.ringsOn(outbox.deviceId())) Duration.ZERO else BACKUP_DELAY
        session.alertPoints(now).filter { (session.id to it.at) !in waits }.forEach { point ->
            val due = point.at + backup
            val job =
                scope.launch {
                    val wait = due - clock.now()
                    if (wait.isPositive()) delay(wait)
                    withContext(NonCancellable) {
                        if (timer.isAlertDue(session.id, point.at)) ring(session, point, minutes)
                    }
                }
            waits[session.id to point.at] = Wait(due, job)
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
        // Last: it makes this surface redraw, and tells the other devices that this moment has passed.
        timer.markAlerted(session.id, clock.now())
    }

    private suspend fun hidden() = TimerAlert("MyRoutines", getString(Res.string.hidden_timer_alert))

    private suspend fun chime(sound: SoundProfile) {
        if (sound.plays) player.play(sound, volume.current())
    }
}

private val BACKUP_DELAY = 30.seconds
