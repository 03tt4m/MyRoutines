package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.designsystem.theme.Density
import it.matteopinna.myroutines.designsystem.theme.TextSize
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private const val ACCENT_FIELD = 4
private const val TEXT_SIZE_FIELD = 7

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoled: Boolean = false,
    val density: Density = Density.STANDARD,
    val reducedMotion: Boolean = false,
    /** Null = the platform default (mint on Windows, blue on Android). */
    val accent: Accent? = null,
    /** "Programmato" theme: light from this minute of the day (default 07:00). */
    val lightFrom: Int = DEFAULT_LIGHT_FROM,
    /** "Programmato" theme: light until this minute of the day (default 20:00). */
    val lightTo: Int = DEFAULT_LIGHT_TO,
    val textSize: TextSize = TextSize.NORMAL,
) {
    companion object {
        const val DEFAULT_LIGHT_FROM = 7 * 60
        const val DEFAULT_LIGHT_TO = 20 * 60
    }
}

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
            store.observe(SettingKeys.accent.key),
            store.observe(SettingKeys.lightFrom.key),
            store.observe(SettingKeys.lightTo.key),
            store.observe(SettingKeys.textSize.key),
        ) { values ->
            AppearanceSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == values[0] } ?: ThemeMode.SYSTEM,
                amoled = values[1].toBoolean(),
                density = Density.entries.firstOrNull { it.name == values[2] } ?: Density.STANDARD,
                reducedMotion = values[3].toBoolean(),
                accent = Accent.fromStorage(values[ACCENT_FIELD]),
                lightFrom = values[5]?.toIntOrNull() ?: AppearanceSettings.DEFAULT_LIGHT_FROM,
                lightTo = values[6]?.toIntOrNull() ?: AppearanceSettings.DEFAULT_LIGHT_TO,
                textSize = TextSize.entries.firstOrNull { it.name == values[TEXT_SIZE_FIELD] } ?: TextSize.NORMAL,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = store.put(SettingKeys.themeMode.key, mode.name)

    suspend fun setAmoled(enabled: Boolean) = store.put(SettingKeys.amoled.key, enabled.toString())

    suspend fun setDensity(density: Density) = store.put(SettingKeys.density.key, density.name)

    suspend fun setReducedMotion(enabled: Boolean) = store.put(SettingKeys.reducedMotion.key, enabled.toString())

    /** An empty value goes back to the platform default (the store has no removal). */
    suspend fun setAccent(accent: Accent?) = store.put(SettingKeys.accent.key, accent?.name.orEmpty())

    suspend fun setLightFrom(minutes: Int) = store.put(SettingKeys.lightFrom.key, minutes.toString())

    suspend fun setLightTo(minutes: Int) = store.put(SettingKeys.lightTo.key, minutes.toString())

    suspend fun setTextSize(size: TextSize) = store.put(SettingKeys.textSize.key, size.name)

    suspend fun reset() {
        val defaults = AppearanceSettings()
        setThemeMode(defaults.themeMode)
        setAmoled(defaults.amoled)
        setDensity(defaults.density)
        setReducedMotion(defaults.reducedMotion)
        setAccent(defaults.accent)
        setLightFrom(defaults.lightFrom)
        setLightTo(defaults.lightTo)
        setTextSize(defaults.textSize)
    }
}
