package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoled: Boolean = false,
)

/** Appearance stays on the device and is never synced (style guide). */
class AppearanceSettingsRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<AppearanceSettings> =
        combine(store.observe(KEY_THEME_MODE), store.observe(KEY_AMOLED)) { mode, amoled ->
            AppearanceSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.SYSTEM,
                amoled = amoled.toBoolean(),
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = store.put(KEY_THEME_MODE, mode.name)

    suspend fun setAmoled(enabled: Boolean) = store.put(KEY_AMOLED, enabled.toString())

    private companion object {
        const val KEY_THEME_MODE = "appearance.theme_mode"
        const val KEY_AMOLED = "appearance.amoled"
    }
}
