package it.matteopinna.myroutines.feature.timer.platform

import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_app
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_app_still
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_silent
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_soft
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_strong
import it.matteopinna.myroutines.feature.timer.resources.channel_alerts_vibration
import it.matteopinna.myroutines.feature.timer.resources.channel_running
import org.jetbrains.compose.resources.getString

/**
 * The notification channels of the timer: one for the ongoing notification and one for each sound
 * profile (ADR 0027). The sound of a channel cannot change after it exists, so a profile is a channel.
 * Standard keeps the id the app always had, so choices made in the system settings stay.
 */
internal class TimerChannels(
    private val notifications: NotificationManager,
) {
    private var ready = false

    /** With [byApp] the channel makes no sound of its own, only the vibration of the profile. */
    fun alertChannel(sound: SoundProfile, byApp: Boolean = false): String =
        if (byApp) {
            if (sound.vibrates) ALERT_APP else ALERT_APP_STILL
        } else {
            systemChannel(sound)
        }

    private fun systemChannel(sound: SoundProfile): String =
        when (sound) {
            SoundProfile.STANDARD -> ALERT_STANDARD
            SoundProfile.SOFT -> ALERT_SOFT
            SoundProfile.STRONG -> ALERT_STRONG
            SoundProfile.VIBRATION -> ALERT_VIBRATION
            SoundProfile.SILENT -> ALERT_SILENT
        }

    suspend fun ensure() {
        if (ready) return
        val running =
            NotificationChannel(
                ONGOING,
                getString(Res.string.channel_running),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) }
        val standard =
            alert(ALERT_STANDARD, getString(Res.string.channel_alerts)).apply { enableVibration(true) }
        val soft = alert(ALERT_SOFT, getString(Res.string.channel_alerts_soft)).apply { enableVibration(false) }
        val strong =
            alert(ALERT_STRONG, getString(Res.string.channel_alerts_strong)).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                enableVibration(true)
                vibrationPattern = STRONG_PATTERN
            }
        val vibration =
            alert(ALERT_VIBRATION, getString(Res.string.channel_alerts_vibration)).apply {
                setSound(null, null)
                enableVibration(true)
            }
        val silent =
            alert(
                ALERT_SILENT,
                getString(Res.string.channel_alerts_silent),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        notifications.createNotificationChannels(listOf(running, standard, soft, strong, vibration, silent))
        notifications.createNotificationChannels(
            listOf(
                appPlayed(ALERT_APP, getString(Res.string.channel_alerts_app), vibrate = true),
                appPlayed(ALERT_APP_STILL, getString(Res.string.channel_alerts_app_still), vibrate = false),
            ),
        )
        ready = true
    }

    private fun appPlayed(id: String, name: String, vibrate: Boolean) =
        alert(id, name).apply {
            setSound(null, null)
            enableVibration(vibrate)
        }

    private fun alert(id: String, name: String, importance: Int = NotificationManager.IMPORTANCE_HIGH) =
        NotificationChannel(id, name, importance)

    companion object {
        const val ONGOING = "timer_running"
        const val ALERT_STANDARD = "timer_alerts"
        const val ALERT_SOFT = "timer_alerts_soft"
        const val ALERT_STRONG = "timer_alerts_strong"
        const val ALERT_VIBRATION = "timer_alerts_vibration"
        const val ALERT_SILENT = "timer_alerts_silent"
        const val ALERT_APP = "timer_alerts_app"
        const val ALERT_APP_STILL = "timer_alerts_app_still"
        private val STRONG_PATTERN = longArrayOf(0, 500, 200, 500, 200, 500)
    }
}
