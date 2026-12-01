package it.matteopinna.myroutines.database.trash

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class TrashTest {
    private val now = 100L * DAY
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(this@TrashTest.now)
        }
    private val driver =
        JdbcSqliteDriver(
            JdbcSqliteDriver.IN_MEMORY,
            Properties().apply { put("foreign_keys", "true") },
            MyRoutinesDatabase.Schema,
        )
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val trash = DeviceIdentityFactory.trash(database, driver, ids, clock, dispatchers)

    @Test
    fun theTrashListsDeletedItemsButNotSubtasksOrPlannerBlocks() =
        runTest {
            task("t1", deletedAt = now - DAY)
            task("t2", parent = "t1", deletedAt = now - DAY)
            task("t3")
            event("e1", deletedAt = now - 2 * DAY)
            event("e2", deletedAt = now - DAY, origin = "PLANNER")

            val items = trash.observe().first()

            assertEquals(listOf("t1" to TrashKind.TASK, "e1" to TrashKind.EVENT), items.map { it.id to it.kind })
        }

    @Test
    fun deletingForGoodTakesDependantsAndKeepsTheLedger() =
        runTest {
            task("t1", deletedAt = now - DAY)
            task("t2", parent = "t1", deletedAt = now - DAY)
            task("t3", parent = "t1")
            exec(
                "INSERT INTO checklist_item(id, task_id, title, position, created_at, updated_at) " +
                    "VALUES ('c1', 't1', 'x', 0, 1, 1)",
            )
            exec(
                "INSERT INTO activity_entry(id, source, title, task_id, started_at, ended_at, duration_ms, outcome, " +
                    "device_id, created_at, updated_at) VALUES ('a1', 'TIMER', 'Studio', 't1', 1, 2, 1, 'COMPLETED', 'd', 1, 1)",
            )

            assertIs<Outcome.Success<Unit>>(trash.purge(listOf(item("t1"))))

            assertEquals(0L, count("SELECT count(*) FROM task WHERE id IN ('t1', 't2')"))
            assertEquals(0L, count("SELECT count(*) FROM checklist_item"))
            // The active subtask stays as a task of its own; the ledger entry stays without the link.
            assertEquals(1L, count("SELECT count(*) FROM task WHERE id = 't3' AND parent_id IS NULL"))
            assertEquals(1L, count("SELECT count(*) FROM activity_entry WHERE id = 'a1' AND task_id IS NULL"))
            assertTrue(database.purgedRowQueries.exists("task/t1").executeAsOne())
            assertTrue(database.purgedRowQueries.exists("task/t2").executeAsOne())
            assertTrue(database.purgedRowQueries.exists("checklist_item/c1").executeAsOne())
            assertEquals(
                1L,
                count("SELECT count(*) FROM sync_outbox WHERE entity_type = 'purged_row' AND entity_id = 'task/t1'"),
            )
        }

    @Test
    fun onlyItemsOlderThanTheRetentionExpireWithADeterministicMarker() =
        runTest {
            task("old", deletedAt = now - 31 * DAY)
            task("recent", deletedAt = now - 5 * DAY)
            task("alive")

            val outcome = trash.purgeExpired()

            assertEquals(1, (outcome as Outcome.Success).value)
            assertEquals(listOf("alive", "recent"), taskIds())
            val marker = database.purgedRowQueries.selectById("task/old").executeAsOne()
            assertEquals(now - 31 * DAY + 30 * DAY, marker.purged_at)
            assertEquals(marker.purged_at, marker.updated_at)
        }

    @Test
    fun aDeletedProjectTakesItsMilestonesAndLeavesItsTasks() =
        runTest {
            exec(
                "INSERT INTO project(id, name, created_at, updated_at, deleted_at) VALUES ('p1', 'Tesi', 1, 1, ${now - DAY})",
            )
            exec(
                "INSERT INTO project_milestone(id, project_id, title, created_at, updated_at) " +
                    "VALUES ('m1', 'p1', 'Bozza', 1, 1)",
            )
            task("t1")

            trash.purge(listOf(TrashItem(TrashKind.PROJECT, "p1", "Tesi", now - DAY)))

            assertEquals(0L, count("SELECT count(*) FROM project"))
            assertEquals(0L, count("SELECT count(*) FROM project_milestone"))
            assertEquals(listOf("t1"), taskIds())
        }

    private fun item(id: String) = TrashItem(TrashKind.TASK, id, id, now)

    private fun task(id: String, parent: String? = null, deletedAt: Long? = null) {
        exec(
            "INSERT INTO task(id, parent_id, title, state, created_at, updated_at, deleted_at) VALUES " +
                "('$id', ${parent?.let { "'$it'" } ?: "NULL"}, '$id', 'TODO', 1, 1, ${deletedAt ?: "NULL"})",
        )
    }

    private fun event(id: String, deletedAt: Long?, origin: String = "USER") {
        exec(
            "INSERT INTO calendar_event(id, title, start_date, end_date, time_zone, created_at, updated_at, " +
                "deleted_at, origin) VALUES ('$id', '$id', '2026-12-01', '2026-12-01', 'Europe/Rome', 1, 1, " +
                "${deletedAt ?: "NULL"}, '$origin')",
        )
    }

    private fun taskIds(): List<String> =
        driver
            .executeQuery(null, "SELECT id FROM task ORDER BY id", { cursor ->
                val found = mutableListOf<String>()
                while (cursor.next().value) found += cursor.getString(0)!!
                QueryResult.Value(found)
            }, 0)
            .value

    private fun count(sql: String): Long =
        driver
            .executeQuery(null, sql, { cursor ->
                cursor.next()
                QueryResult.Value(cursor.getLong(0)!!)
            }, 0)
            .value

    private fun exec(sql: String) {
        driver.execute(null, sql, 0)
    }

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}
