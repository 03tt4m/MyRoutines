package it.matteopinna.myroutines.app.settings

import app.cash.turbine.test
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppearanceSettingsRepositoryTest {
    private class InMemoryStore : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
    }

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
}
