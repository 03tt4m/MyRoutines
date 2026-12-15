package it.matteopinna.myroutines.feature.timer.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

private const val FILE_NAME = "timer-sound"
private const val PERCENT = 100f

class AndroidTimerSoundPlayer(
    private val context: Context,
) : TimerSoundPlayer {
    private val file get() = File(context.filesDir, FILE_NAME)

    override suspend fun hasCustom(): Boolean = withContext(Dispatchers.IO) { file.isFile }

    override suspend fun import(bytes: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            if (bytes.size > TimerSoundPlayer.MAX_BYTES) return@withContext false
            val candidate = File(context.cacheDir, FILE_NAME)
            candidate.writeBytes(bytes)
            val playable = prepared(Uri.fromFile(candidate), alarm = false)?.also { it.release() } != null
            if (playable) candidate.copyTo(file, overwrite = true)
            candidate.delete()
            playable
        }

    override suspend fun removeCustom() {
        withContext(Dispatchers.IO) { file.delete() }
    }

    override suspend fun play(profile: SoundProfile, volumePercent: Int) {
        val alarm = profile == SoundProfile.STRONG
        val type = if (alarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
        val source = if (hasCustom()) Uri.fromFile(file) else RingtoneManager.getDefaultUri(type)
        val player = withContext(Dispatchers.IO) { prepared(source, alarm) } ?: return
        try {
            player.setVolume(volumePercent / PERCENT, volumePercent / PERCENT)
            // A broadcast receiver lives a few seconds: longer files are cut.
            withTimeoutOrNull(TimerSoundPlayer.MAX_SECONDS.seconds) {
                suspendCancellableCoroutine { continuation ->
                    player.setOnCompletionListener { continuation.resume(Unit) }
                    player.start()
                }
            }
        } finally {
            player.release()
        }
    }

    /** Null when the source cannot be played. The notification stream stays quiet when the phone is silenced. */
    private fun prepared(source: Uri, alarm: Boolean): MediaPlayer? {
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            player.setDataSource(context, source)
            player.prepare()
            player
        } catch (_: IOException) {
            player.release()
            null
        } catch (_: IllegalStateException) {
            // A ringtone that is gone or not readable (on storage that is not mounted, for example).
            player.release()
            null
        } catch (_: IllegalArgumentException) {
            player.release()
            null
        } catch (_: SecurityException) {
            player.release()
            null
        }
    }
}
