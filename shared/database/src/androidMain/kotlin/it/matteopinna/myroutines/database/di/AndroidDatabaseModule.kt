package it.matteopinna.myroutines.database.di

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import it.matteopinna.myroutines.core.logging.DiagnosticLog
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.backup.AutomaticBackups
import it.matteopinna.myroutines.database.backup.BackupStore
import it.matteopinna.myroutines.database.backup.EmptySchema
import it.matteopinna.myroutines.database.backup.FileBackupStore
import it.matteopinna.myroutines.database.backup.ScratchDriverFactory
import it.matteopinna.myroutines.database.logging.FileLogger
import org.koin.dsl.binds
import org.koin.dsl.module
import java.io.File
import kotlin.time.Clock

val androidDatabaseModule =
    module {
        single { FileLogger(File(get<Context>().filesDir, LOG_FOLDER), get()) } binds
            arrayOf(Logger::class, DiagnosticLog::class)
        single<BackupStore> { FileBackupStore(File(get<Context>().filesDir, BACKUP_FOLDER)) }
        single<ScratchDriverFactory> {
            val context = get<Context>()
            ScratchDriverFactory { AndroidSqliteDriver(schema = EmptySchema, context = context, name = null) }
        }
        single<SqlDriver> {
            val store = get<BackupStore>()
            val clock = get<Clock>()
            val logger = get<Logger>()
            AndroidSqliteDriver(
                schema = MyRoutinesDatabase.Schema,
                context = get(),
                name = DATABASE_FILE_NAME,
                callback =
                    object : AndroidSqliteDriver.Callback(MyRoutinesDatabase.Schema) {
                        override fun onConfigure(db: SupportSQLiteDatabase) {
                            db.setForeignKeyConstraintsEnabled(true)
                            db.enableWriteAheadLogging()
                        }

                        // Runs before the migration, while the file still has the old schema and data.
                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                            AutomaticBackups.beforeMigration(AndroidSqliteDriver(db), store, clock, logger)
                            super.onUpgrade(db, oldVersion, newVersion)
                        }
                    },
            )
        }
    }

private const val BACKUP_FOLDER = "backups"
private const val LOG_FOLDER = "logs"
