package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleTasksMigrationTest {
    @Test
    fun version34GainsTheGoogleTasksTablesAndKeepsTheTasks() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 34)
        driver.execute(
            null,
            "INSERT INTO task(id, title, state, created_at, updated_at) VALUES ('t1', 'Tesi', 'TODO', 1, 1)",
            0,
        )

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 34, newVersion = MyRoutinesDatabase.Schema.version)

        val database = MyRoutinesDatabase(driver)
        val queries = database.googleTasksQueries
        assertEquals(
            "Tesi",
            database.taskQueries
                .selectById("t1")
                .executeAsOne()
                .title,
        )
        queries.insertList("l", "Lista")
        queries.insertBinding("l", 1, null, null, 1, 1, 1)
        queries.insertLink("t1", "l", "g", "{}", null, 1, 1)
        queries.insertPending("p", "l", null, "Pane", "", null, 1, 0)
        assertEquals(1, queries.selectLinks().executeAsList().size)
        assertEquals(listOf("p"), queries.selectWaiting().executeAsList().map { it.id })
        assertTrue(queries.selectConflicts().executeAsList().isEmpty())
    }
}
