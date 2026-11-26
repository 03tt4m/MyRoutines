package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.theme.Density
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoled: Boolean = false,
    val density: Density = Density.STANDARD,
    val reducedMotion: Boolean = false,
)

/** Appearance stays on the device and is never synced (style guide). */
class AppearanceSettingsRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<AppearanceSettings> =
        combine(
            store.observe(SettingKeys.themeMode.key),
            store.observe(SettingKeys.amoled.key),
            store.observe(SettingKeys.density.key),
            store.observe(SettingKeys.reducedMotion.key),
        ) { mode, amoled, density, reducedMotion ->
            AppearanceSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.SYSTEM,
                amoled = amoled.toBoolean(),
                density = Density.entries.firstOrNull { it.name == density } ?: Density.STANDARD,
                reducedMotion = reducedMotion.toBoolean(),
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = store.put(SettingKeys.themeMode.key, mode.name)

    suspend fun setAmoled(enabled: Boolean) = store.put(SettingKeys.amoled.key, enabled.toString())

    suspend fun setDensity(density: Density) = store.put(SettingKeys.density.key, density.name)

    suspend fun setReducedMotion(enabled: Boolean) = store.put(SettingKeys.reducedMotion.key, enabled.toString())

    suspend fun reset() {
        val defaults = AppearanceSettings()
        setThemeMode(defaults.themeMode)
        setAmoled(defaults.amoled)
        setDensity(defaults.density)
        setReducedMotion(defaults.reducedMotion)
    }
}
