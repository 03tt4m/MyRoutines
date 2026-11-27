package it.matteopinna.myroutines.sync.config

/** Cloud identifiers baked in at build time (docs/setup-account.md). Blank values mean a local-only build. */
data class SyncConfig(
    val projectId: String,
    val apiKey: String,
    val webClientId: String,
    val desktopClientId: String,
    val desktopClientSecret: String,
    val realtimeDatabaseUrl: String = "",
) {
    val realtimeDatabaseEnabled: Boolean get() = realtimeDatabaseUrl.startsWith("https://", ignoreCase = true)

    val isComplete: Boolean get() = projectId.isNotBlank() && apiKey.isNotBlank() && webClientId.isNotBlank()

    companion object {
        fun fromBuild(): SyncConfig = buildSyncConfig
    }
}

/** What other devices see about this one in the account's device list. */
data class DeviceDescription(
    val name: String,
    val platform: String,
)
