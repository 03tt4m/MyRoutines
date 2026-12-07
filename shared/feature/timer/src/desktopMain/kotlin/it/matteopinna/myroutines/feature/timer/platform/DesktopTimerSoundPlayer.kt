package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import it.matteopinna.myroutines.notifications.platform.Chime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.FloatControl
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.UnsupportedAudioFileException
import kotlin.math.log10
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.seconds

private const val FILE_NAME = "timer-sound"
private const val PERCENT = 100f
private const val DECIBELS = 20f

/** Windows plays personal files in the formats Java reads: WAV, AIFF and AU. */
class DesktopTimerSoundPlayer(
    directory: File,
) : TimerSoundPlayer {
    private val file = File(directory, FILE_NAME)

    override suspend fun hasCustom(): Boolean = withContext(Dispatchers.IO) { file.isFile }

    override suspend fun import(bytes: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            val readable = bytes.size <= TimerSoundPlayer.MAX_BYTES && isAudio(bytes)
            if (readable) file.writeBytes(bytes)
            readable
        }

    override suspend fun removeCustom() {
        withContext(Dispatchers.IO) { file.delete() }
    }

    override suspend fun play(profile: SoundProfile, volumePercent: Int) {
        withContext(Dispatchers.IO) {
            if (!file.isFile || !playFile(volumePercent)) Chime.play(styleOf(profile), volumePercent)
        }
    }

    private fun isAudio(bytes: ByteArray): Boolean =
        try {
            AudioSystem.getAudioInputStream(ByteArrayInputStream(bytes)).close()
            true
        } catch (_: UnsupportedAudioFileException) {
            false
        } catch (_: IOException) {
            false
        }

    /** False when the file cannot be played now; the usual signal then takes its place. */
    private suspend fun playFile(volumePercent: Int): Boolean =
        try {
            AudioSystem.getAudioInputStream(file).use { stream ->
                AudioSystem.getClip().use { clip ->
                    clip.open(stream)
                    clip.setShare(volumePercent / PERCENT)
                    clip.start()
                    delay(minOf(clip.microsecondLength.microseconds, TimerSoundPlayer.MAX_SECONDS.seconds))
                }
            }
            true
        } catch (_: UnsupportedAudioFileException) {
            false
        } catch (_: LineUnavailableException) {
            false
        } catch (_: IOException) {
            false
        }

    private fun Clip.setShare(share: Float) {
        if (!isControlSupported(FloatControl.Type.MASTER_GAIN)) return
        val gain = getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
        gain.value = (DECIBELS * log10(share)).coerceIn(gain.minimum, gain.maximum)
    }

    private fun styleOf(profile: SoundProfile): Chime.Style =
        when (profile) {
            SoundProfile.SOFT -> Chime.Style.SOFT
            SoundProfile.STRONG -> Chime.Style.STRONG
            else -> Chime.Style.STANDARD
        }
}
