package it.matteopinna.myroutines.notifications.platform

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val LOW_BYTE = 0xFF
private const val BITS_PER_BYTE = 8

/**
 * A short two-note chime, synthesized so the app ships no audio file. Silent if the PC has no
 * audio output: a missing sound must never break a timer or a reminder.
 */
object Chime {
    private const val SAMPLE_RATE = 44_100f
    private val NOTES = listOf(880.0 to 0.18, 1318.5 to 0.42)

    fun play() {
        runCatching {
            val format = AudioFormat(SAMPLE_RATE, 16, 1, true, false)
            val samples = synthesize()
            AudioSystem.getSourceDataLine(format).use { line ->
                line.open(format)
                line.start()
                line.write(samples, 0, samples.size)
                line.drain()
            }
        }
    }

    private fun synthesize(): ByteArray {
        val out = ArrayList<Byte>()
        for ((frequency, seconds) in NOTES) {
            val count = (SAMPLE_RATE * seconds).toInt()
            for (i in 0 until count) {
                val t = i / SAMPLE_RATE
                val envelope = exp(-4.0 * t / seconds) * minOf(1.0, i / 200.0)
                val value = (sin(2 * PI * frequency * t) * envelope * 0.35 * Short.MAX_VALUE).toInt()
                out += (value and LOW_BYTE).toByte()
                out += (value shr BITS_PER_BYTE and LOW_BYTE).toByte()
            }
        }
        return out.toByteArray()
    }
}
