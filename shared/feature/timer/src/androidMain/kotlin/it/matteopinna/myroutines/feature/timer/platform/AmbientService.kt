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
import it.matteopinna.myroutines.feature.timer.domain.AmbientSound
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.ambient_playing
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import kotlin.concurrent.thread

private const val SAMPLE_RATE = 44_100
private const val BLOCK = 4_410
private const val NOTIFICATION_ID = 1003

/** A media playback service that exists only while the ambient sound plays. */
class AmbientService : Service() {
    @Volatile
    private var current: AmbientChoice? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val sound = AmbientSound.entries.firstOrNull { it.name == intent?.getStringExtra(EXTRA_SOUND) }
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (intent == null || sound == null) {
            stopSelf()
        } else {
            val choice = AmbientChoice(sound, intent.getIntExtra(EXTRA_VOLUME, 0))
            current = choice
            thread(name = "ambient") { run(choice) }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        current = null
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

    private fun run(choice: AmbientChoice) {
        val track =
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
        val generator = AmbientGenerator(choice)
        val samples = ShortArray(BLOCK)
        track.play()
        while (current === choice) {
            generator.fill(samples)
            track.write(samples, 0, samples.size)
        }
        track.release()
    }

    companion object {
        const val EXTRA_SOUND = "sound"
        const val EXTRA_VOLUME = "volume"
    }
}
