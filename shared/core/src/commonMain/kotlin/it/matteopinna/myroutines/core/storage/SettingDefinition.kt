package it.matteopinna.myroutines.core.storage

/** Where a setting lives: only on this device, or shared across the user's devices (picked up by sync later). */
enum class SettingScope { DEVICE, SHARED }

/** A key of [KeyValueStore] together with its scope, so sync can collect the shared ones from one registry. */
data class SettingDefinition(
    val key: String,
    val scope: SettingScope,
)

/** The keys declared [SettingScope.SHARED], given by the app to the store and to the sync. */
data class SharedSettings(
    val keys: Set<String>,
)
