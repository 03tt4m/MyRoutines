package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LedgerMigrationTest {
    @Test
    fun anEntryFromVersion35KeepsItsTimeAndCountsForItsTask() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 35)
        driver.execute(
            null,
            "INSERT INTO activity_entry(id, source, title, started_at, ended_at, duration_ms, outcome, device_id, " +
                "created_at, updated_at) VALUES ('a', 'MANUAL', 'Studio', 1, 61, 60, 'COMPLETED', 'd', 1, 1)",
            0,
        )

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 35, newVersion = MyRoutinesDatabase.Schema.version)

        val database = MyRoutinesDatabase(driver)
        val row = database.activityEntryQueries.selectById("a").executeAsOne()
        assertNull(row.quantity)
        assertEquals(60, row.duration_ms)
        assertEquals(
            1,
            database.searchQueries
                .searchActivity("%", "%", 10)
                .executeAsList()
                .size,
        )
        assertEquals(
            1,
            database.activityEntryQueries
                .selectLive()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.activityAttributionQueries
                .selectForActivity("a")
                .executeAsList()
                .size,
        )
    }
}
