package it.matteopinna.myroutines.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.database.backup.SqliteTables
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecentMigrationTest {
    @Test
    fun projectMilestonesAndLinksMigrateLikeAFreshDatabase() {
        val migrated = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        migrated.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(migrated, oldVersion = 1, newVersion = MyRoutinesDatabase.Schema.version)
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyRoutinesDatabase.Schema.create(fresh)

        val columns = { driver: JdbcSqliteDriver, table: String ->
            driver
                .executeQuery(null, "SELECT name FROM pragma_table_info('$table')", { cursor ->
                    val names = mutableListOf<String>()
                    while (cursor.next().value) names += cursor.getString(0)!!
                    QueryResult.Value(names.toSet())
                }, 0)
                .value
        }
        for (table in listOf("task", "project_milestone", "project_link")) {
            assertEquals(columns(fresh, table), columns(migrated, table), table)
        }
        assertTrue("milestone_id" in columns(migrated, "task"))
    }

    @Test
    fun customFieldsTemplatesAndProjectHistoryMigrateLikeAFreshDatabase() {
        val migrated = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        migrated.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(migrated, oldVersion = 1, newVersion = MyRoutinesDatabase.Schema.version)
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyRoutinesDatabase.Schema.create(fresh)

        val columns = { driver: JdbcSqliteDriver, table: String ->
            driver
                .executeQuery(null, "SELECT name FROM pragma_table_info('$table')", { cursor ->
                    val names = mutableListOf<String>()
                    while (cursor.next().value) names += cursor.getString(0)!!
                    QueryResult.Value(names.toSet())
                }, 0)
                .value
        }
        val tables =
            listOf("project", "project_tag", "project_event", "custom_field", "custom_field_value", "item_template")
        for (table in tables) {
            assertEquals(columns(fresh, table), columns(migrated, table), table)
            assertTrue(columns(migrated, table).isNotEmpty(), table)
        }
        assertTrue("parent_id" in columns(migrated, "project"))
    }

    @Test
    fun routineTriggerColumnsMigrateLikeAFreshDatabase() {
        val migrated = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        migrated.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(migrated, oldVersion = 1, newVersion = MyRoutinesDatabase.Schema.version)
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyRoutinesDatabase.Schema.create(fresh)

        val columns = { driver: JdbcSqliteDriver ->
            driver
                .executeQuery(null, "SELECT name FROM pragma_table_info('routine')", { cursor ->
                    val names = mutableListOf<String>()
                    while (cursor.next().value) names += cursor.getString(0)!!
                    QueryResult.Value(names.toSet())
                }, 0)
                .value
        }
        assertEquals(columns(fresh), columns(migrated))
        assertTrue("trigger_mode" in columns(migrated) && "trigger_conditions" in columns(migrated))
    }

    @Test
    fun aTaskFromVersion33KeepsItsDataAndGetsTheScheduleDefaults() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 33)
        driver.execute(
            null,
            "INSERT INTO task(id, title, state, due_date, estimate_minutes, created_at, updated_at) " +
                "VALUES ('t1', 'Tesi', 'TODO', '2026-12-10', 45, 1, 1)",
            0,
        )

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 33, newVersion = MyRoutinesDatabase.Schema.version)

        val row = MyRoutinesDatabase(driver).taskQueries.selectById("t1").executeAsOne()
        assertEquals("Tesi", row.title)
        assertEquals("2026-12-10", row.due_date)
        assertEquals(45, row.estimate_minutes)
        assertEquals(null, row.start_date)
        assertEquals(null, row.preferred_date)
        assertEquals(null, row.estimate_min_minutes)
        assertEquals(null, row.estimate_max_minutes)
        assertEquals(0, row.opportunistic)
        assertEquals(null, row.difficulty)
    }

    @Test
    fun aDatabaseFromVersion36GainsTheTableForColumnsOfNewerVersions() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 36)

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 36, newVersion = MyRoutinesDatabase.Schema.version)

        val queries = MyRoutinesDatabase(driver).syncExtraQueries
        queries.save("task", "t1", "{}")
        queries.save("task", "t1", """{"x":1}""")
        assertEquals("""{"x":1}""", queries.select("task", "t1").executeAsOne())
        assertFalse("sync_extra" in SqliteTables(driver).dataTables())
    }

    @Test
    fun aTaskFromVersion60IsNotToReview() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 60)
        driver.execute(
            null,
            "INSERT INTO task(id, title, state, created_at, updated_at) VALUES ('t', 'a', 'TODO', 1, 1)",
            0,
        )

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 60, newVersion = MyRoutinesDatabase.Schema.version)

        assertEquals(
            0,
            MyRoutinesDatabase(driver)
                .taskQueries
                .selectById("t")
                .executeAsOne()
                .needs_review,
        )
    }
}
