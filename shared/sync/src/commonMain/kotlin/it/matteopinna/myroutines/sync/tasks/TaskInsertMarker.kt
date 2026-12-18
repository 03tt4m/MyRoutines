package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The task being sent to Google, written before the request. Tasks gives no id to choose, so if the answer is lost
 * the next pass finds the task already there only by this note and links it instead of sending it twice.
 */
internal class TaskInsertMarker(
    private val settings: KeyValueStore,
) {
    @Serializable
    data class Entry(
        val taskId: String,
        val listId: String,
        val snapshot: TaskSnapshot,
    )

    suspend fun start(entry: Entry) = settings.put(KEY, json.encodeToString(Entry.serializer(), entry))

    suspend fun clear() = settings.put(KEY, "")

    suspend fun pending(): Entry? =
        settings
            .observe(KEY)
            .first()
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString(Entry.serializer(), it) }.getOrNull() }

    private companion object {
        const val KEY = "google_tasks.insert_marker"
        val json = Json { ignoreUnknownKeys = true }
    }
}
