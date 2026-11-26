package it.matteopinna.myroutines.core.storage

import kotlinx.coroutines.flow.Flow

/** Device-local preferences (theme, layout). Synced configuration will use its own versioned model. */
interface KeyValueStore {
    fun observe(key: String): Flow<String?>

    suspend fun put(key: String, value: String)
}
