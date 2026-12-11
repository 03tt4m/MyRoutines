package it.matteopinna.myroutines.core.storage

/** Where a setting lives: only on this device, or shared across the user's devices (picked up by sync later). */
enum class SettingScope { DEVICE, SHARED }

/** A key of [KeyValueStore] together with its scope, so sync can collect the shared ones from one registry. */
data class SettingDefinition(
    val key: String,
    val scope: SettingScope,
)

/**
 * Which settings follow the account to the other devices (ADR 0053), given by the app to the store and to
 * the sync: the declared [keys] and every key under [prefixes], including the ones written for a single
 * day, never those in [deviceOnly].
 */
data class SharedSettings(
    val keys: Set<String>,
    val prefixes: Set<String> = emptySet(),
    val deviceOnly: Set<String> = emptySet(),
) {
    operator fun contains(key: String): Boolean =
        key !in deviceOnly && (key in keys || prefixes.any(key::startsWith))
}
