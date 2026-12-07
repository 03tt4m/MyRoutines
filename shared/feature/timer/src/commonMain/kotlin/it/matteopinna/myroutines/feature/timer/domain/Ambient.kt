package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Background sounds the app makes by itself, with no audio file (ADR 0035). */
enum class AmbientSound { OFF, WHITE, BROWN, RAIN }

data class AmbientChoice(
    val sound: AmbientSound = AmbientSound.OFF,
    val volumePercent: Int = AmbientSettings.DEFAULT_VOLUME,
)

/** The choice of this device. */
class AmbientSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<AmbientChoice> =
        combine(store.observe(SOUND_KEY), store.observe(VOLUME_KEY)) { sound, volume ->
            AmbientChoice(
                sound = AmbientSound.entries.firstOrNull { it.name == sound } ?: AmbientSound.OFF,
                volumePercent = volume?.toIntOrNull()?.coerceIn(MIN_VOLUME, MAX_VOLUME) ?: DEFAULT_VOLUME,
            )
        }

    suspend fun setSound(sound: AmbientSound) = store.put(SOUND_KEY, sound.name)

    suspend fun setVolume(percent: Int) = store.put(VOLUME_KEY, percent.coerceIn(MIN_VOLUME, MAX_VOLUME).toString())

    companion object {
        const val SOUND_KEY = "timer.sound_ambient"
        const val VOLUME_KEY = "timer.sound_ambient_volume"
        const val MIN_VOLUME = 10
        const val MAX_VOLUME = 100
        const val DEFAULT_VOLUME = 50
    }
}

/** What plays it on each platform; [play] replaces what is already playing. */
interface AmbientPlayer {
    fun play(choice: AmbientChoice)

    fun stop()
}

/** Ambient sound accompanies a running timer, not its breaks. */
fun ambientFor(session: TimerSession?, choice: AmbientChoice): AmbientChoice? {
    val working =
        session != null &&
            !session.isPaused &&
            session.kind != TimerKind.POMODORO_BREAK &&
            session.kind != TimerKind.POMODORO_LONG_BREAK
    return choice.takeIf { working && it.sound != AmbientSound.OFF }
}
