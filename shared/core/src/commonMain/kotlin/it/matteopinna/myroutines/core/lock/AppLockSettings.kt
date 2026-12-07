package it.matteopinna.myroutines.core.lock

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** The app lock of this device: never synced (ADR 0030). */
data class AppLockSettings(
    val enabled: Boolean = false,
    val delayMinutes: Int = DEFAULT_DELAY_MINUTES,
) {
    val delay: Duration get() = delayMinutes.minutes

    companion object {
        const val DEFAULT_DELAY_MINUTES = 1
        val DELAY_CHOICES = listOf(1, 5, 15, 60)
    }
}

class AppLockRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<AppLockSettings> =
        combine(store.observe(ENABLED_KEY), store.observe(DELAY_KEY)) { enabled, delay ->
            AppLockSettings(
                enabled = enabled == "true",
                delayMinutes =
                    delay?.toIntOrNull()?.takeIf { it in AppLockSettings.DELAY_CHOICES }
                        ?: AppLockSettings.DEFAULT_DELAY_MINUTES,
            )
        }

    suspend fun current(): AppLockSettings = observe().first()

    suspend fun setEnabled(enabled: Boolean) = store.put(ENABLED_KEY, enabled.toString())

    suspend fun setDelayMinutes(minutes: Int) = store.put(DELAY_KEY, minutes.toString())

    companion object {
        const val ENABLED_KEY = "lock.enabled"
        const val DELAY_KEY = "lock.delay_minutes"
    }
}
