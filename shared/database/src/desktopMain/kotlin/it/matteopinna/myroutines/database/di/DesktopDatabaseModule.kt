package it.matteopinna.myroutines.database.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.logging.ConsoleLogger
import it.matteopinna.myroutines.core.logging.DiagnosticLog
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.backup.AutomaticBackups
import it.matteopinna.myroutines.database.backup.BackupStore
import it.matteopinna.myroutines.database.backup.FileBackupStore
import it.matteopinna.myroutines.database.backup.ScratchDriverFactory
import it.matteopinna.myroutines.database.logging.FileLogger
import org.koin.dsl.binds
import org.koin.dsl.module
import java.io.File
import java.util.Properties
import kotlin.time.Clock

fun desktopDatabaseModule(dataDirectory: File) =
    module {
        single { FileLogger(File(dataDirectory, LOG_FOLDER), get()) } binds arrayOf(Logger::class, DiagnosticLog::class)
        single<BackupStore> { FileBackupStore(File(dataDirectory, BACKUP_FOLDER)) }
        single<ScratchDriverFactory> { ScratchDriverFactory { JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) } }
        single<SqlDriver> {
            val url = "jdbc:sqlite:${File(dataDirectory, DATABASE_FILE_NAME).absolutePath}"
            createDesktopDriver(url, get<BackupStore>(), get<Clock>(), get<Logger>())
        }
    }

/** Creates or migrates the schema through PRAGMA user_version, saving the old data first. */
internal fun createDesktopDriver(
    url: String,
    store: BackupStore? = null,
    clock: Clock = Clock.System,
    logger: Logger = ConsoleLogger(),
): SqlDriver {
    if (store != null && url != JdbcSqliteDriver.IN_MEMORY) {
        // A schema-less connection reads the old version and data before the migrating one touches them.
        val raw = JdbcSqliteDriver(url)
        try {
            AutomaticBackups.beforeMigration(raw, store, clock, logger)
        } finally {
            raw.close()
        }
    }
    val properties = Properties().apply { put("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(url, properties, MyRoutinesDatabase.Schema)
    if (url != JdbcSqliteDriver.IN_MEMORY) driver.execute(null, "PRAGMA journal_mode=WAL", 0)
    return driver
}

internal const val BACKUP_FOLDER = "backups"
internal const val LOG_FOLDER = "logs"
