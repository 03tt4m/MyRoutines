package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.storage.SharedSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlin.time.Clock

private const val SETTINGS = "app_setting"

internal class SqlKeyValueStore(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val outbox: SyncOutbox? = null,
    private val sharedSettings: () -> SharedSettings = { SharedSettings(emptySet()) },
) : KeyValueStore {
    override fun observe(key: String): Flow<String?> =
        database.appSettingQueries
            .selectValue(key)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .distinctUntilChanged()

    override suspend fun put(key: String, value: String) {
        withContext(dispatchers.io) {
            val now = clock.now().toEpochMilliseconds()
            database.transaction {
                database.appSettingQueries.upsert(key, value, now)
                // Shared settings follow the account to the other devices (ADR 0007); the row is the payload.
                if (outbox != null && key in sharedSettings()) {
                    outbox.record(SETTINGS, key, now, SyncOperation.UPSERT, value)
                }
            }
        }
    }
}
