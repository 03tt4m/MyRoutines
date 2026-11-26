package it.matteopinna.myroutines.database.di

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SqlKeyValueStore
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.task.TaskSync
import org.koin.dsl.module

/** Platform modules must provide the [SqlDriver]. */
val databaseModule =
    module {
        single { MyRoutinesDatabase(get<SqlDriver>()) }
        single<KeyValueStore> { SqlKeyValueStore(get(), get(), get()) }
        single { DeviceIdentity(get(), get(), get()) }
        single { SyncOutbox(get(), get(), get()) }
        single { ActivityLedger(get(), get(), get(), get()) }
        single { TaskSync(get(), get(), get()) }
    }

internal const val DATABASE_FILE_NAME = "myroutines.db"
