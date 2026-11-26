package it.matteopinna.myroutines.database.di

import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import org.koin.dsl.module

val androidDatabaseModule =
    module {
        single<SqlDriver> {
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
                    },
            )
        }
    }
