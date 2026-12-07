package it.matteopinna.myroutines.feature.timer.domain

import kotlin.random.Random

private const val BROWN_STEP = 0.02f
private const val BROWN_LEAK = 1.02f
private const val BROWN_GAIN = 3.5f
private const val WHITE_GAIN = 0.35f
private const val RAIN_HISS = 0.25f
private const val RAIN_BODY = 1.6f
private const val DROP_CHANCE = 0.0006f
private const val DROP_DECAY = 0.992f
private const val DROP_GAIN = 0.5f
private const val PERCENT = 100f

/** Endless mono 16-bit samples of one ambient sound: successive calls continue where the last one ended. */
class AmbientGenerator(
    private val choice: AmbientChoice,
    private val random: Random = Random.Default,
) {
    private var brown = 0f
    private var drop = 0f

    fun fill(samples: ShortArray) {
        val volume = choice.volumePercent / PERCENT
        for (index in samples.indices) {
            val value = (next() * volume).coerceIn(-1f, 1f)
            samples[index] = (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun next(): Float {
        val white = random.nextFloat() * 2 - 1
        // Integrating white noise, with a small leak so it never drifts away, gives the deeper brown noise.
        brown = (brown + BROWN_STEP * white) / BROWN_LEAK
        return when (choice.sound) {
            AmbientSound.OFF -> 0f
            AmbientSound.WHITE -> white * WHITE_GAIN
            AmbientSound.BROWN -> brown * BROWN_GAIN
            AmbientSound.RAIN -> rain(white)
        }
    }

    /** A soft hiss over a low body, with short random drops. */
    private fun rain(white: Float): Float {
        if (random.nextFloat() < DROP_CHANCE) drop = DROP_GAIN
        drop *= DROP_DECAY
        return brown * RAIN_BODY + white * (RAIN_HISS * WHITE_GAIN + drop)
    }
}
