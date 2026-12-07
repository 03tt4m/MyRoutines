package it.matteopinna.myroutines.feature.timer.platform

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.platform.hideOnLockScreen
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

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
) : TimerSurface {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val channels = TimerChannels(notifications)

    override suspend fun show(session: TimerSession?) {
        channels.ensure()
        if (session == null) {
            notifications.cancel(ONGOING_ID)
            alarms.cancel(alarmIntent(null))
            return
        }
        scheduleAlarm(session)
        if (!canNotify()) return
        notifications.notify(ONGOING_ID, ongoing(session))
    }

    /**
     * Called from the alarm, also when the process was not running. [phase] is where a plan is now: a change of
     * phase replaces the last alert and stays out of the notification center, only the end is recorded there.
     */
    suspend fun alert(request: TimerAlertRequest) {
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
        if (!canNotify()) return
        val notification =
            Notification
                .Builder(context, channels.alertChannel(request.sound))
                .setSmallIcon(config.smallIcon)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(openApp())
                .setAutoCancel(true)
                .apply { hideIfPrivate(channels.alertChannel(request.sound)) }
                .build()
        notifications.notify(ALERT_ID, notification)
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

    private fun scheduleAlarm(session: TimerSession) {
        val next = session.alertPoints(clock.now()).firstOrNull()
        if (next == null || session.target == null) {
            alarms.cancel(alarmIntent(null))
            return
        }
        val intent = alarmIntent(session.copy(events = emptyList()))
        val at = next.at.toEpochMilliseconds()
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    /** One alarm at a time: the same request code replaces the previous one. */
    private fun alarmIntent(session: TimerSession?): PendingIntent {
        val intent =
            Intent(context, TimerAlarmReceiver::class.java).apply {
                if (session != null) {
                    putExtra(TimerAlarmReceiver.EXTRA_KIND, session.kind.name)
                    putExtra(TimerAlarmReceiver.EXTRA_TITLE, session.title)
                    putExtra(TimerAlarmReceiver.EXTRA_TARGET_MINUTES, session.target?.inWholeMinutes ?: 0L)
                    putExtra(TimerAlarmReceiver.EXTRA_SOUND, session.sound.name)
                    putExtra(TimerAlarmReceiver.EXTRA_ROUNDS, session.plan?.rounds ?: 0)
                }
            }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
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
        const val ALARM_REQUEST = 2001
    }
}
