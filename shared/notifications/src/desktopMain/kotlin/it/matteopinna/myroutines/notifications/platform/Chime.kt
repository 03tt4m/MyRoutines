package it.matteopinna.myroutines.notifications.platform

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val LOW_BYTE = 0xFF
private const val BITS_PER_BYTE = 8
private const val PERCENT = 100.0

/**
 * A short two-note chime, synthesized so the app ships no audio file. Silent if the PC has no
 * audio output: a missing sound must never break a timer or a reminder.
 */
object Chime {
    private const val SAMPLE_RATE = 44_100f
    private val NOTES = listOf(880.0 to 0.18, 1318.5 to 0.42)
    private const val STRONG_REPEATS = 3

    /** How loud and long the signal is: a single quiet note, the usual two notes, or the two notes three times. */
    enum class Style { SOFT, STANDARD, STRONG }

    fun play(style: Style = Style.STANDARD, volumePercent: Int = 100) {
        runCatching {
            val format = AudioFormat(SAMPLE_RATE, 16, 1, true, false)
            val samples = synthesize(style, volumePercent / PERCENT)
            AudioSystem.getSourceDataLine(format).use { line ->
                line.open(format)
                line.start()
                line.write(samples, 0, samples.size)
                line.drain()
            }
        }
    }

    private fun synthesize(style: Style, share: Double): ByteArray {
        val out = ArrayList<Byte>()
        val notes =
            when (style) {
                Style.SOFT -> listOf(NOTES.last())
                Style.STANDARD -> NOTES
                Style.STRONG -> List(STRONG_REPEATS) { NOTES }.flatten()
            }
        val gain = share * if (style == Style.SOFT) 0.2 else 0.35
        for ((frequency, seconds) in notes) {
            val count = (SAMPLE_RATE * seconds).toInt()
            for (i in 0 until count) {
                val t = i / SAMPLE_RATE
                val envelope = exp(-4.0 * t / seconds) * minOf(1.0, i / 200.0)
                val value = (sin(2 * PI * frequency * t) * envelope * gain * Short.MAX_VALUE).toInt()
                out += (value and LOW_BYTE).toByte()
                out += (value shr BITS_PER_BYTE and LOW_BYTE).toByte()
            }
        }
        return out.toByteArray()
    }
}
