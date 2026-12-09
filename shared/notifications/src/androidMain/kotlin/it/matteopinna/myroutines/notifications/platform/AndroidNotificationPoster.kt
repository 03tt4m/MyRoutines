package it.matteopinna.myroutines.notifications.platform

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.action_complete
import it.matteopinna.myroutines.notifications.resources.channel_reminders
import it.matteopinna.myroutines.notifications.resources.channel_reminders_quiet
import it.matteopinna.myroutines.notifications.resources.snooze_in
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/** What the app module supplies: the status bar icon and the activity a tap opens. */
data class AndroidNotificationsConfig(
    val smallIcon: Int,
    val activity: Class<out Activity>,
)

/**
 * System notifications for reminders, with "Completa" and "Rinvia", and one exact alarm for the next
 * pass of the engine: the process may be gone by then, the alarm brings it back.
 */
class AndroidNotificationPoster(
    private val context: Context,
    private val config: AndroidNotificationsConfig,
    private val settings: ReminderSettings,
    private val privacy: LockScreenPrivacy,
) : NotificationPoster {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private var channelsReady = false

    override suspend fun post(entries: List<NotificationEntry>) {
        if (!canNotify()) return
        ensureChannels()
        val snooze = settings.current().snoozeMinutes
        entries.forEach { entry -> notifications.notify(TAG, entry.id.hashCode(), build(entry, snooze)) }
    }

    override suspend fun cancel(id: String) {
        notifications.cancel(TAG, id.hashCode())
    }

    override fun scheduleWake(at: Instant?) {
        val intent = wakeIntent()
        if (at == null) return alarms.cancel(intent)
        val millis = at.toEpochMilliseconds()
        // USE_EXACT_ALARM is granted at install; the inexact fallback only covers a revoked permission.
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        }
    }

    private suspend fun build(entry: NotificationEntry, snoozeMinutes: Int): Notification {
        val channel = if (entry.silent) QUIET_CHANNEL else CHANNEL
        val builder =
            Notification
                .Builder(context, channel)
                .setSmallIcon(config.smallIcon)
                .setContentTitle(entry.title)
                .setContentText(entry.body)
                .setCategory(
                    if (entry.kind ==
                        NotificationKind.TIMER
                    ) {
                        Notification.CATEGORY_ALARM
                    } else {
                        Notification.CATEGORY_REMINDER
                    },
                ).setWhen(entry.dueAt.toEpochMilliseconds())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(openIntent(entry.id))
                .setDeleteIntent(actionIntent(ReminderActionReceiver.READ, entry.id))
        if (privacy.hideContent()) builder.hideOnLockScreen(context, channel, config.smallIcon)
        if (entry.canComplete) {
            builder.addAction(action(ReminderActionReceiver.COMPLETE, entry.id, getString(Res.string.action_complete)))
        }
        if (entry.kind == NotificationKind.REMINDER) {
            val label = getString(Res.string.snooze_in, ReminderLabels.duration(snoozeMinutes))
            builder.addAction(action(ReminderActionReceiver.SNOOZE, entry.id, label))
        }
        return builder.build()
    }

    private fun action(command: String, entryId: String, label: String): Notification.Action =
        Notification.Action.Builder(null, label, actionIntent(command, entryId)).build()

    private fun actionIntent(command: String, entryId: String): PendingIntent {
        val intent =
            Intent(context, ReminderActionReceiver::class.java)
                .setAction(command)
                .putExtra(ReminderActionReceiver.EXTRA_ENTRY_ID, entryId)
        return PendingIntent.getBroadcast(
            context,
            (command + entryId).hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openIntent(entryId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            entryId.hashCode(),
            Intent(context, config.activity)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_OPEN_ENTRY, entryId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** One alarm at a time: the same request code replaces the previous one. */
    private fun wakeIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            WAKE_REQUEST,
            Intent(context, ReminderAlarmReceiver::class.java).setAction(ReminderAlarmReceiver.WAKE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun canNotify(): Boolean =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Creates the channels if they are not there yet, so that their sound can be chosen in the system settings. */
    suspend fun ensureChannels() {
        if (channelsReady) return
        val loud =
            NotificationChannel(CHANNEL, getString(Res.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH)
                .apply { enableVibration(true) }
        val quiet =
            NotificationChannel(
                QUIET_CHANNEL,
                getString(Res.string.channel_reminders_quiet),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        notifications.createNotificationChannels(listOf(loud, quiet))
        channelsReady = true
    }

    companion object {
        /** Extra of the activity intent: the center entry the user tapped. */
        const val EXTRA_OPEN_ENTRY = "it.matteopinna.myroutines.notifications.OPEN_ENTRY"
        private const val TAG = "reminder"
        const val CHANNEL = "reminders"
        private const val QUIET_CHANNEL = "reminders_quiet"
        private const val WAKE_REQUEST = 3001
    }
}
