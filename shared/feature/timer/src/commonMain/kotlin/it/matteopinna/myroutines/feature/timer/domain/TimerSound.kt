package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The alert volume of this device, as a share of the system volume (ADR 0033). */
class TimerVolume(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<Int> = store.observe(KEY).map(::parse)

    suspend fun current(): Int = observe().first()

    suspend fun set(percent: Int) = store.put(KEY, percent.coerceIn(MIN, MAX).toString())

    private fun parse(value: String?): Int = value?.toIntOrNull()?.coerceIn(MIN, MAX) ?: MAX

    companion object {
        const val KEY = "timer.sound_volume"
        const val MIN = 10
        const val MAX = 100
    }
}

/** The personal audio file of this device and the playback of alerts the system cannot play by itself. */
interface TimerSoundPlayer {
    suspend fun hasCustom(): Boolean

    /** Keeps a copy of [bytes] as the alert sound; false if they are not audio this device can play. */
    suspend fun import(bytes: ByteArray): Boolean

    suspend fun removeCustom()

    /** Plays the personal file, or the usual signal of [profile], and returns when it ends. */
    suspend fun play(profile: SoundProfile, volumePercent: Int)

    companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
        const val MAX_SECONDS = 8
    }
}
