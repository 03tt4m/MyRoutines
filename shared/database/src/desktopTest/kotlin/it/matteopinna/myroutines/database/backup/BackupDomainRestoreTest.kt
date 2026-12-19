package it.matteopinna.myroutines.database.backup

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupDomainRestoreTest : BackupServiceFixture() {
    @Test
    fun anyFutureTableIsCoveredWithoutCodeChanges() =
        runTest {
            val service = service(this)
            driver.execute(
                null,
                "CREATE TABLE future_thing (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, weight REAL, cover BLOB)",
                0,
            )
            driver.execute(null, "INSERT INTO future_thing VALUES ('g1', 'Maratona', 0.5, x'00FF10')", 0)
            val bytes = (service.exportJson() as Outcome.Success).value
            driver.execute(null, "DELETE FROM future_thing", 0)

            // The new table exists in the rehearsal, so the restore refills it.
            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            service.restore(preview)

            val row =
                driver
                    .executeQuery(null, "SELECT title, weight, hex(cover) FROM future_thing", { c ->
                        c.next()
                        app.cash.sqldelight.db.QueryResult
                            .Value(Triple(c.getString(0), c.getDouble(1), c.getString(2)))
                    }, 0)
                    .value
            assertEquals(Triple("Maratona", 0.5, "0010FF".let { "00FF10" }), row)
        }

    @Test
    fun goalsAndMilestonesSurviveBackupAndRestore() =
        runTest {
            val service = service(this)
            driver.execute(
                null,
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, " +
                    "created_at, updated_at) " +
                    "VALUES ('g1', 'Maratona', 'TIME', '2026-01-01', 100.5, 100.5, 1, 1)",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO goal_milestone(id, goal_id, title, threshold, created_at, updated_at) " +
                    "VALUES ('m1', 'g1', 'Meta', 50.0, 1, 1)",
                0,
            )
            val bytes = (service.exportJson() as Outcome.Success).value
            driver.execute(null, "DELETE FROM goal_milestone", 0)
            driver.execute(null, "DELETE FROM goal", 0)

            database.googleTasksQueries.insertList("inbox", "Le mie attività")
            database.googleTasksQueries.setListUpdatedMin("2026-12-05T00:00:00Z", "inbox")

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertTrue(preview.tables.any { it.table == "goal" && it.rows == 1L })
            assertIs<Outcome.Success<Unit>>(service.restore(preview))
            // Google Tasks downloads everything again after a restore (E-A3-5).
            assertEquals(
                null,
                database.googleTasksQueries
                    .selectLists()
                    .executeAsOne()
                    .updated_min,
            )

            assertEquals(
                1,
                database.goalQueries
                    .selectAll()
                    .executeAsList()
                    .size,
            )
            assertEquals(
                "Meta",
                database.goalMilestoneQueries
                    .selectById("m1")
                    .executeAsOne()
                    .title,
            )
        }

    @Test
    fun repeatingTasksAndDependenciesSurviveBackupAndRestore() =
        runTest {
            val service = service(this)
            database.taskRecurrenceQueries.insert(
                "s1",
                "WEEKLY",
                2,
                5,
                "SCHEDULE",
                "2026-11-23",
                "2026-12-07",
                null,
                null,
                1,
                0,
                "SKIP",
                90,
                1,
                1,
                "",
            )
            listOf("t1" to "s1", "t2" to null).forEach { (id, series) ->
                database.taskQueries.insertOccurrence(
                    id,
                    null,
                    "Attività $id",
                    "",
                    "TODO",
                    0,
                    0,
                    "2026-11-23",
                    0,
                    null,
                    null,
                    0,
                    null,
                    1,
                    1,
                    null,
                    null,
                    "TARGET",
                    series,
                    series?.let { "2026-11-23" },
                )
            }
            database.taskDependencyQueries.insert("d1", "t2", "t1", "STRICT", "AND", 1, 1)
            val bytes = (service.exportJson() as Outcome.Success).value
            // Children first: the restore must cope with any order of the foreign keys.
            driver.execute(null, "DELETE FROM task_dependency", 0)
            driver.execute(null, "DELETE FROM task", 0)
            driver.execute(null, "DELETE FROM task_recurrence", 0)

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertTrue(preview.tables.any { it.table == "task_recurrence" && it.rows == 1L })
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            val series = database.taskRecurrenceQueries.selectById("s1").executeAsOne()
            assertEquals("SKIP", series.missed)
            assertEquals(90L, series.keep_days)
            assertEquals(
                "s1",
                database.taskQueries
                    .selectById("t1")
                    .executeAsOne()
                    .recurrence_id,
            )
            assertEquals(
                "t1",
                database.taskDependencyQueries
                    .selectPrerequisites("t2")
                    .executeAsOne()
                    .other_id,
            )
        }
}
