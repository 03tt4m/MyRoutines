package it.matteopinna.myroutines.feature.timer.platform

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.IBinder
import it.matteopinna.myroutines.feature.timer.domain.AmbientChoice
import it.matteopinna.myroutines.feature.timer.domain.AmbientGenerator
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.ambient_playing
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

private const val SAMPLE_RATE = 44_100
private const val BLOCK = 4_410
private const val NOTIFICATION_ID = 1003

/**
 * A media playback service that exists only while the ambient sound plays. Android closes the app when a
 * service started with startForegroundService is stopped before it calls startForeground, so the service
 * always calls it first and then checks [wanted]: a stop that came in between makes it stop itself.
 */
class AmbientService : Service() {
    @Volatile
    private var current: AmbientChoice? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val shown = showNotification()
        starting.updateAndGet { (it - 1).coerceAtLeast(0) }
        val choice = wanted
        if (!shown || choice == null) {
            stopSelf()
        } else if (choice !== current) {
            current = choice
            thread(name = "ambient") { run(choice) }
        }
        return START_NOT_STICKY
    }

    /** False when Android does not allow it now (for example right after a reboot): the sound stays off. */
    private fun showNotification(): Boolean =
        try {
            startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            foreground = true
            true
        } catch (_: IllegalStateException) {
            false
        } catch (_: SecurityException) {
            false
        }

    override fun onDestroy() {
        current = null
        foreground = false
        super.onDestroy()
    }

    private fun notification(): Notification {
        val channels = TimerChannels(getSystemService(NotificationManager::class.java))
        // A service must show its notification at once, so the texts are read here and now.
        val title =
            runBlocking {
                channels.ensure()
                getString(Res.string.ambient_playing)
            }
        return Notification
            .Builder(this, TimerChannels.ONGOING)
            .setSmallIcon(KoinPlatform.getKoin().get<AndroidTimerConfig>().smallIcon)
            .setContentTitle(title)
            .build()
    }

    /** Plays until another choice or a stop; if the audio cannot start, the service ends instead of the app. */
    private fun run(choice: AmbientChoice) {
        val track =
            try {
                newTrack()
            } catch (_: UnsupportedOperationException) {
                return stopIfStill(choice)
            }
        try {
            if (track.state != AudioTrack.STATE_INITIALIZED) return stopIfStill(choice)
            val generator = AmbientGenerator(choice)
            val samples = ShortArray(BLOCK)
            track.play()
            while (current === choice) {
                generator.fill(samples)
                track.write(samples, 0, samples.size)
            }
        } catch (_: IllegalStateException) {
            stopIfStill(choice)
        } finally {
            track.release()
        }
    }

    private fun stopIfStill(choice: AmbientChoice) {
        if (current === choice) stopSelf()
    }

    private fun newTrack(): AudioTrack =
        AudioTrack
            .Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(
                AudioFormat
                    .Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            ).build()

    companion object {
        /** The sound to play; null once stopped. Set by [AndroidAmbientPlayer] before it starts the service. */
        @Volatile
        internal var wanted: AmbientChoice? = null

        /** Starts asked of Android that have not reached [onStartCommand] yet. */
        internal val starting = AtomicInteger(0)

        /** Whether a live instance has already called startForeground, so stopping it is safe. */
        @Volatile
        internal var foreground = false
    }
}
