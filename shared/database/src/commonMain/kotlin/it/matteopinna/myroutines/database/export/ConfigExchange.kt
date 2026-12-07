package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ConfigFile(
    val version: Int,
    val settings: Map<String, String>,
)

/** The settings as a file to carry elsewhere (ADR 0039): only the [keys] the app declares. */
class ConfigExchange(
    private val store: KeyValueStore,
    private val keys: Set<String>,
) {
    suspend fun export(): ByteArray {
        val values = keys.sorted().mapNotNull { key -> store.observe(key).first()?.let { key to it } }
        return Json.encodeToString(ConfigFile(VERSION, values.toMap())).encodeToByteArray()
    }

    /** What an import would write; null when the file is not a configuration of a version known here. */
    fun read(bytes: ByteArray): Map<String, String>? {
        val file =
            runCatching { Json.decodeFromString<ConfigFile>(bytes.decodeToString(throwOnInvalidSequence = true)) }
                .getOrNull()
        return file?.takeIf { it.version in 1..VERSION }?.settings?.filterKeys { it in keys }
    }

    suspend fun apply(values: Map<String, String>) {
        values.forEach { (key, value) -> if (key in keys) store.put(key, value) }
    }

    private companion object {
        const val VERSION = 1
    }
}
