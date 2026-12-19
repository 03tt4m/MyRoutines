package it.matteopinna.myroutines.feature.timer.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

private const val ALARM_REQUEST = 2001
private const val KEY_AT = "at"
private const val KEY_SLOT = "slot"

/** The exact alarm of the next point where the running timer has to alert. */
internal class TimerAlarms(
    private val context: Context,
    private val clock: Clock,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    // Kept on disk: the process may be new when the timer is stopped or settled.
    private val store = context.getSharedPreferences("timer-alarm", Context.MODE_PRIVATE)

    fun cancel() {
        val slot = PendingAlarm.slotToCancel(last(), clock.now()) ?: return
        alarms.cancel(alarmIntent(null, slot))
        store.edit().clear().apply()
    }

    /** [delay] puts the alarm of a device that does not sound the alerts after the one that does (a backup). */
    fun schedule(session: TimerSession, delay: Duration = Duration.ZERO) {
        val now = clock.now()
        val next = session.alertPoints(now).firstOrNull()
        if (next == null || session.target == null) {
            cancel()
            return
        }
        val slot = PendingAlarm.slotForNext(last(), now)
        val intent = alarmIntent(session.copy(events = emptyList()), slot, next.at, delay.isPositive())
        val at = (next.at + delay).toEpochMilliseconds()
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
        store
            .edit()
            .putLong(KEY_AT, at)
            .putInt(KEY_SLOT, slot)
            .apply()
    }

    private fun last(): PendingAlarm? =
        if (store.contains(KEY_AT)) {
            PendingAlarm(Instant.fromEpochMilliseconds(store.getLong(KEY_AT, 0)), store.getInt(KEY_SLOT, 0))
        } else {
            null
        }

    /** The same slot replaces the previous alarm; the other one leaves a due alarm alone. */
    private fun alarmIntent(
        session: TimerSession?,
        slot: Int,
        pointAt: Instant? = null,
        backup: Boolean = false,
    ): PendingIntent {
        val intent =
            Intent(context, TimerAlarmReceiver::class.java).apply {
                if (session != null) {
                    putExtra(TimerAlarmReceiver.EXTRA_KIND, session.kind.name)
                    putExtra(TimerAlarmReceiver.EXTRA_TITLE, session.title)
                    putExtra(TimerAlarmReceiver.EXTRA_TARGET_MINUTES, session.target?.inWholeMinutes ?: 0L)
                    putExtra(TimerAlarmReceiver.EXTRA_SOUND, session.sound.name)
                    putExtra(TimerAlarmReceiver.EXTRA_ROUNDS, session.plan?.rounds ?: 0)
                    putExtra(TimerAlarmReceiver.EXTRA_SESSION, session.id)
                    putExtra(TimerAlarmReceiver.EXTRA_POINT_AT, pointAt?.toEpochMilliseconds() ?: 0L)
                    putExtra(TimerAlarmReceiver.EXTRA_BACKUP, backup)
                }
            }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST + slot,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
