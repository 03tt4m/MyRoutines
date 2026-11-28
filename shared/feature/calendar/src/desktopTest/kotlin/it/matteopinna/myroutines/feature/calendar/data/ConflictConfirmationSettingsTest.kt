package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ConflictConfirmationSettingsTest {
    @Test
    fun settingsDefaultToSeriousAndPersistTheSelectedPolicy() =
        runTest {
            val store = MemoryKeyValueStore()
            val settings = ConflictConfirmationSettings(store)

            assertEquals(ConflictConfirmationPolicy.SERIOUS, settings.observe().first())
            settings.set(ConflictConfirmationPolicy.ALL)
            assertEquals(ConflictConfirmationPolicy.ALL, settings.observe().first())
            assertEquals("ALL", store.observe(ConflictConfirmationSettings.KEY).first())
        }

    private class MemoryKeyValueStore : KeyValueStore {
        private val values = mutableMapOf<String, MutableStateFlow<String?>>()

        override fun observe(key: String): Flow<String?> = values.getOrPut(key) { MutableStateFlow(null) }

        override suspend fun put(key: String, value: String) {
            values.getOrPut(key) { MutableStateFlow(null) }.value = value
        }
    }
}
