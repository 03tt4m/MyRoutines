package it.matteopinna.myroutines.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MigrationTest {
    @Test
    fun migratingFromVersion1CreatesEveryLaterTable() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // Version 1 schema as shipped in 0.1.0-alpha.1.
        driver.execute(
            null,
            "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            0,
        )
        driver.execute(null, "INSERT INTO app_setting VALUES ('appearance.theme_mode', 'DARK', 1)", 0)

        MyRoutinesDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = MyRoutinesDatabase.Schema.version)
        val database = MyRoutinesDatabase(driver)

        database.inboxItemQueries.insert("i1", "Comprare il latte", "QUICK_CAPTURE", 1, 1)
        assertEquals(1, database.inboxItemQueries.countOpen().executeAsOne())
        assertEquals("DARK", database.appSettingQueries.selectValue("appearance.theme_mode").executeAsOne())
        assertEquals(null, database.timerSessionQueries.selectActive().executeAsOneOrNull())
        assertEquals(
            0,
            database.activityEntryQueries
                .selectBetween(0, Long.MAX_VALUE)
                .executeAsList()
                .size,
        )
        assertEquals(0, database.timerPresetQueries.countAll().executeAsOne())
        assertEquals(
            0,
            database.timerInterruptionQueries
                .selectForSession("none")
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.routineQueries
                .selectAll()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.projectQueries
                .selectAll()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.labelQueries
                .selectTags()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.labelQueries
                .selectCategories()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.calendarEventQueries
                .selectInRange(from = "2026-01-01", to = "2026-12-31")
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.taskQueries
                .selectPlannable()
                .executeAsList()
                .size,
        )
        assertEquals(
            null,
            database.planReviewQueries
                .selectFor("DAY", "2026-11-26")
                .executeAsOneOrNull(),
        )
        assertEquals(
            0,
            database.goalQueries
                .selectAll()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.goalQueries
                .selectLinkedActivity(0)
                .executeAsList()
                .size,
        )
        database.reminderQueries.insert("r1", "TASK", "t1", "DUE", 1440, 540, 0, 1, 1)
        assertEquals(
            1,
            database.reminderQueries
                .selectActive()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.quietPeriodQueries
                .selectActive()
                .executeAsList()
                .size,
        )
        assertEquals(0, database.notificationEntryQueries.countUnread().executeAsOne())
        assertEquals(
            0,
            database.taskRecurrenceQueries
                .selectActive()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.taskDependencyQueries
                .selectActiveEdges()
                .executeAsList()
                .size,
        )
        assertEquals(
            0,
            database.taskQueries
                .selectOverdue("2026-11-26")
                .executeAsList()
                .size,
        )
    }

    @Test
    fun migratedTaskTableHasTheSameColumnsAsAFreshOne() {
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
                .executeQuery(null, "SELECT name FROM pragma_table_info('task')", { cursor ->
                    val names = mutableListOf<String>()
                    while (cursor.next().value) names += cursor.getString(0)!!
                    QueryResult.Value(names.toSet())
                }, 0)
                .value
        }
        assertEquals(columns(fresh), columns(migrated))
        assertTrue("context" in columns(migrated) && "energy" in columns(migrated))
    }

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
}
