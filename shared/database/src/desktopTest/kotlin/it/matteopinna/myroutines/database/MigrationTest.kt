package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
