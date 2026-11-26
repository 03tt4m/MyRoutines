package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class SqlKeyValueStore(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : KeyValueStore {
    override fun observe(key: String): Flow<String?> =
        database.appSettingQueries
            .selectValue(key)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .distinctUntilChanged()

    override suspend fun put(key: String, value: String) {
        withContext(dispatchers.io) {
            database.appSettingQueries.upsert(key, value, clock.now().toEpochMilliseconds())
        }
    }
}
