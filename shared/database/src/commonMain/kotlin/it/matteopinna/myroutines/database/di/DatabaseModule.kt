package it.matteopinna.myroutines.database.di

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SqlKeyValueStore
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.backup.AutomaticBackups
import it.matteopinna.myroutines.database.backup.BackupService
import it.matteopinna.myroutines.database.backup.DataEraser
import it.matteopinna.myroutines.database.backup.SelectiveRestore
import it.matteopinna.myroutines.database.export.ActivityExchange
import it.matteopinna.myroutines.database.export.CsvExporter
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.database.sync.SyncReconciler
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.trash.Trash
import org.koin.core.scope.Scope
import org.koin.dsl.module

/** Platform modules must provide the [SqlDriver], a `BackupStore` and a `ScratchDriverFactory`. */
val databaseModule =
    module {
        single { MyRoutinesDatabase(get<SqlDriver>()) }
        single<KeyValueStore> { SqlKeyValueStore(get(), get(), get(), get(), sharedSettings()) }
        single { DeviceIdentity(get(), get(), get()) }
        single { SyncOutbox(get(), get(), get()) }
        single { ActivityLedger(get(), get(), get(), get()) }
        single { TaskDurationLearner(get(), get()) }
        single { TaskSync(get(), get(), get()) }
        single { BackupService(get(), get(), get(), get(), get(), get(), get()) }
        single { AutomaticBackups(get(), get(), get(), get(), get()) }
        single { CsvExporter(get(), get(), get(), get()) }
        single { DataEraser(get(), get(), get()) }
        single { SelectiveRestore(get(), get(), get(), get(), get(), get(), sharedSettings()) }
        single { ActivityExchange(get(), get(), get(), get()) }
        single { SyncRows(get(), get(), get(), get(), get(), get(), get(), sharedSettings(), reconcilers()) }
        single { Trash(get(), get(), get(), get(), get()) }
    }

/** Shared setting keys, from the app module when present (tests of single modules run without it). */
private fun Scope.sharedSettings(): () -> SharedSettings {
    val scope = this
    return { scope.getOrNull<SharedSettings>() ?: SharedSettings(emptySet()) }
}

/** Feature modules that fix derived rows after a download (ADR 0009), read when a sync applies. */
private fun Scope.reconcilers(): () -> List<SyncReconciler> {
    val scope = this
    return { scope.getAll<SyncReconciler>() }
}

internal const val DATABASE_FILE_NAME = "myroutines.db"
