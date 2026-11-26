package it.matteopinna.myroutines.database.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import org.koin.dsl.module
import java.io.File
import java.util.Properties

fun desktopDatabaseModule(dataDirectory: File) =
    module {
        single<SqlDriver> { createDesktopDriver("jdbc:sqlite:${File(dataDirectory, DATABASE_FILE_NAME).absolutePath}") }
    }

/** Creates or migrates the schema through PRAGMA user_version. */
internal fun createDesktopDriver(url: String): SqlDriver {
    val properties = Properties().apply { put("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(url, properties, MyRoutinesDatabase.Schema)
    if (url != JdbcSqliteDriver.IN_MEMORY) driver.execute(null, "PRAGMA journal_mode=WAL", 0)
    return driver
}
