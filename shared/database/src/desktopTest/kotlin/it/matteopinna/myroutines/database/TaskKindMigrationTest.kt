package it.matteopinna.myroutines.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals

/** Migration 48 (ADR 0046): the size of existing tasks comes from their estimate; no time is invented. */
class TaskKindMigrationTest {
    @Test
    fun existingTasksGetASizeFromTheirEstimate() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE task (id TEXT, estimate_minutes INTEGER, estimate_min_minutes INTEGER)",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO task VALUES ('none', NULL, NULL), ('zero', 0, NULL), ('quick', 5, NULL), " +
                "('normal', 10, NULL), ('timed', 15, NULL), ('range', NULL, 20)",
            0,
        )

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 48, newVersion = 49)

        val sizes =
            driver
                .executeQuery(null, "SELECT id, size, planned_minute FROM task", { cursor ->
                    val rows = mutableMapOf<String, Pair<String, Long?>>()
                    while (cursor.next().value) rows[cursor.getString(0)!!] = cursor.getString(1)!! to cursor.getLong(2)
                    QueryResult.Value(rows)
                }, 0)
                .value
        assertEquals(
            mapOf(
                "none" to ("NORMAL" to null as Long?),
                "zero" to ("NORMAL" to null as Long?),
                "quick" to ("QUICK" to null as Long?),
                "normal" to ("NORMAL" to null as Long?),
                "timed" to ("TIMED" to null as Long?),
                "range" to ("TIMED" to null as Long?),
            ),
            sizes,
        )
    }
}
