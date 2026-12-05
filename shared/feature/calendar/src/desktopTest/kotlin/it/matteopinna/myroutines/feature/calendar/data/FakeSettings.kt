package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeSettings : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
}
