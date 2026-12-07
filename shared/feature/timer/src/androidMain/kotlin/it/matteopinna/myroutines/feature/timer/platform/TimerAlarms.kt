package it.matteopinna.myroutines.feature.timer.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import kotlin.time.Clock

private const val ALARM_REQUEST = 2001

/** The exact alarm of the next point where the running timer has to alert. */
internal class TimerAlarms(
    private val context: Context,
    private val clock: Clock,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun cancel() = alarms.cancel(alarmIntent(null))

    fun schedule(session: TimerSession) {
        val next = session.alertPoints(clock.now()).firstOrNull()
        if (next == null || session.target == null) {
            cancel()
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
}
