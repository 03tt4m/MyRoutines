package it.matteopinna.myroutines.feature.timer.platform

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.platform.TimerDoNotDisturb
import it.matteopinna.myroutines.notifications.platform.hideOnLockScreen
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What the app module supplies: the status bar icon and the screen a notification opens. */
data class AndroidTimerConfig(
    val smallIcon: Int,
    val activity: Class<out Activity>,
)

/**
 * Ongoing notification with a system chronometer, so nothing ticks in the app, plus an exact alarm
 * for the target. No foreground service: the timer lives in the database, not in a process.
 */
class AndroidTimerSurface(
    private val context: Context,
    private val config: AndroidTimerConfig,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val center: NotificationCenter,
    private val privacy: LockScreenPrivacy,
    private val sound: TimerAlertSound,
    private val doNotDisturb: TimerDoNotDisturb,
    private val outbox: SyncOutbox,
) : TimerSurface {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = TimerAlarms(context, clock)
    private val channels = TimerChannels(notifications)

    override suspend fun show(session: TimerSession?) {
        channels.ensure()
        doNotDisturb.apply(working = session != null && !session.isPaused && !session.kind.isBreak)
        if (session == null) {
            // The alarm stays: a timer that ends by itself closes as it rings, and a backup alarm must still ask,
            // 30 seconds later, whether the other device sounded (E-A8-3). The alarm checks that itself.
            notifications.cancel(ONGOING_ID)
            return
        }
        // The device that does not sound the alerts only backs the other one up, a little later.
        alarms.schedule(session, if (session.ringsOn(outbox.deviceId())) Duration.ZERO else BACKUP_DELAY)
        if (!canNotify()) return
        notifications.notify(ONGOING_ID, ongoing(session))
    }

    /**
     * Called from the alarm, also when the process was not running. [phase] is where a plan is now: a change of
     * phase replaces the last alert and stays out of the notification center, only the end is recorded there.
     * True when the app has to play the sound itself.
     */
    suspend fun alert(request: TimerAlertRequest): Boolean {
        channels.ensure()
        val phase = request.phase?.takeIf { request.kind.isPlan && !it.finished }
        val (headline, text) =
            if (phase != null) {
                TimerTexts.phaseAlert(phase)
            } else {
                TimerTexts.alert(request.kind, request.targetMinutes, request.rounds)
            }
        val title = if (request.title.isBlank()) headline else "$headline: ${request.title}"
        if (phase == null) center.record(timerNotification(title, text, clock.now()))
        // Without the permission there is no notification to ring: the app plays the sound itself.
        if (!canNotify()) return request.sound.plays
        val byApp = sound.playedByApp(request.sound)
        val channel = channels.alertChannel(request.sound, byApp)
        val notification =
            Notification
                .Builder(context, channel)
                .setSmallIcon(config.smallIcon)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(openApp())
                .setAutoCancel(true)
                // Out of the way by itself: the alert is only worth keeping while the sound is playing.
                .setTimeoutAfter(ALERT_TIMEOUT_MS)
                .apply { hideIfPrivate(channel) }
                .build()
        notifications.notify(ALERT_ID, notification)
        return byApp
    }

    private suspend fun ongoing(session: TimerSession): Notification {
        val now = clock.now()
        // A plan counts down to its next change of phase, the others to their target.
        val targetAt = session.alertPoints(now).firstOrNull()?.at ?: session.targetAt()
        val builder =
            Notification
                .Builder(context, TimerChannels.ONGOING)
                .setSmallIcon(config.smallIcon)
                .setContentTitle(TimerTexts.headline(session, now))
                .setSubText(TimerTexts.kindLabel(session, now))
                .setContentText(TimerTexts.status(session, now, zones.current()))
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(!session.isPaused)
                .setContentIntent(openApp())
        if (!session.isPaused) {
            // The system draws the running time: a countdown to the target, or the time spent.
            builder.setUsesChronometer(true)
            if (targetAt != null && targetAt > now) {
                builder.setChronometerCountDown(true).setWhen(targetAt.toEpochMilliseconds())
            } else {
                builder.setWhen((now - session.elapsedAt(now)).toEpochMilliseconds())
            }
        }
        if (session.isPaused) {
            builder.addAction(action(TimerActionReceiver.RESUME, session.id, getString(Res.string.resume)))
        } else {
            builder.addAction(action(TimerActionReceiver.PAUSE, session.id, getString(Res.string.pause)))
        }
        if (session.kind == TimerKind.POMODORO_WORK) {
            builder.addAction(action(TimerActionReceiver.START_BREAK, session.id, getString(Res.string.start_break)))
        }
        builder.hideIfPrivate(TimerChannels.ONGOING)
        builder.addAction(action(TimerActionReceiver.FINISH, session.id, getString(Res.string.stop)))
        return builder.build()
    }

    private suspend fun Notification.Builder.hideIfPrivate(channel: String) {
        if (privacy.hideContent()) hideOnLockScreen(context, channel, config.smallIcon)
    }

    private fun action(command: String, sessionId: String, label: String): Notification.Action {
        val intent =
            Intent(context, TimerActionReceiver::class.java)
                .setAction(command)
                .putExtra(TimerActionReceiver.EXTRA_SESSION_ID, sessionId)
        val pending =
            PendingIntent.getBroadcast(
                context,
                command.hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return Notification.Action.Builder(null, label, pending).build()
    }

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, config.activity).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

    private fun canNotify(): Boolean =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val ONGOING_ID = 1001
        const val ALERT_ID = 1002
        const val ALERT_TIMEOUT_MS = 60_000L
        val BACKUP_DELAY = 30.seconds
    }
}
