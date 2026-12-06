package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** ADR 0022: rows written before the new columns keep their data and get empty values. */
class AdvancedFieldsMigrationTest {
    private fun databaseAt(version: Long): JdbcSqliteDriver {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = version)
        return driver
    }

    private fun JdbcSqliteDriver.upgradeFrom(version: Long): MyRoutinesDatabase {
        MyRoutinesDatabase.Schema.migrate(this, oldVersion = version, newVersion = MyRoutinesDatabase.Schema.version)
        return MyRoutinesDatabase(this)
    }

    @Test
    fun aTaskFromVersion37HasNoNotBeforeDayAndNoWrittenTimeLeft() {
        val driver = databaseAt(37)
        driver.execute(
            null,
            "INSERT INTO task(id, title, state, due_date, estimate_minutes, created_at, updated_at) " +
                "VALUES ('t1', 'Tesi', 'TODO', '2026-12-10', 45, 1, 1)",
            0,
        )

        val row =
            driver
                .upgradeFrom(37)
                .taskQueries
                .selectById("t1")
                .executeAsOne()

        assertEquals(45, row.estimate_minutes)
        assertNull(row.earliest_date)
        assertNull(row.remaining_minutes)
        assertNull(row.remaining_baseline_minutes)
    }
}
