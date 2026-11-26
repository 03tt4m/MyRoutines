package it.matteopinna.myroutines.app.settings

import app.cash.turbine.test
import it.matteopinna.myroutines.designsystem.theme.Density
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppearanceSettingsRepositoryTest {
    @Test
    fun defaultsWhenNothingStored() =
        runTest {
            val repository = AppearanceSettingsRepository(InMemoryStore())
            repository.observe().test {
                assertEquals(AppearanceSettings(), awaitItem())
            }
        }

    @Test
    fun persistsThemeAndAmoled() =
        runTest {
            val repository = AppearanceSettingsRepository(InMemoryStore())
            repository.setThemeMode(ThemeMode.DARK)
            repository.setAmoled(true)
            repository.observe().test {
                assertEquals(AppearanceSettings(ThemeMode.DARK, amoled = true), awaitItem())
            }
        }

    @Test
    fun unknownStoredValueFallsBackToSystem() =
        runTest {
            val store = InMemoryStore().apply { put("appearance.theme_mode", "PURPLE") }
            AppearanceSettingsRepository(store).observe().test {
                assertEquals(ThemeMode.SYSTEM, awaitItem().themeMode)
            }
        }

    @Test
    fun persistsDensityAndResetRestoresDefaults() =
        runTest {
            val repository = AppearanceSettingsRepository(InMemoryStore())
            repository.setDensity(Density.COMPACT)
            repository.setThemeMode(ThemeMode.DARK)
            repository.observe().test {
                assertEquals(Density.COMPACT, awaitItem().density)
                repository.reset()
                assertEquals(AppearanceSettings(), expectMostRecentItem())
            }
        }
}
