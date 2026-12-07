package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.AmbientChoice
import it.matteopinna.myroutines.feature.timer.domain.AmbientGenerator
import it.matteopinna.myroutines.feature.timer.domain.AmbientPlayer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import kotlin.concurrent.thread

private const val SAMPLE_RATE = 44_100f
private const val BITS = 16
private const val BLOCK = 4_410

/** Writes generated sound to the default output on its own thread; silent if the PC has none. */
class DesktopAmbientPlayer : AmbientPlayer {
    @Volatile
    private var current: AmbientChoice? = null

    override fun play(choice: AmbientChoice) {
        current = choice
        thread(isDaemon = true, name = "ambient") { run(choice) }
    }

    override fun stop() {
        current = null
    }

    /** Ends as soon as another choice, or silence, takes its place. */
    private fun run(choice: AmbientChoice) {
        val format = AudioFormat(SAMPLE_RATE, BITS, 1, true, false)
        try {
            AudioSystem.getSourceDataLine(format).use { line ->
                line.open(format)
                line.start()
                val generator = AmbientGenerator(choice)
                val samples = ShortArray(BLOCK)
                val bytes = ByteBuffer.allocate(BLOCK * 2).order(ByteOrder.LITTLE_ENDIAN)
                while (current === choice) {
                    generator.fill(samples)
                    bytes.asShortBuffer().put(samples)
                    line.write(bytes.array(), 0, bytes.capacity())
                }
            }
        } catch (_: LineUnavailableException) {
            // A missing sound must never break a timer.
        } catch (_: IllegalArgumentException) {
            // No output device that takes this format.
        }
    }
}
