package it.matteopinna.myroutines.sync.tasks

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.put
import java.util.Properties

abstract class GoogleTasksFixture {
    internal val clock = TestClock(millis = 1_796_000_000_000)
    internal val google = FakeGoogleTasks { clock.millis }

    internal val driver =
        JdbcSqliteDriver(
            JdbcSqliteDriver.IN_MEMORY,
            Properties().apply { put("foreign_keys", "true") },
            MyRoutinesDatabase.Schema,
        )
    internal val database = MyRoutinesDatabase(driver)
    private var nextId = 0
    private val ids = IdGenerator { "local-${++nextId}" }
    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val memory = MemoryStore()
    internal val settings = TasksSettings(memory, outbox, DeviceDescription("Telefono", "Android"))
    internal val store = GoogleTaskStore(database, outbox, clock)
    private val writer = DirectWriter()
    internal val tokens =
        object : TasksTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }
    private val api = GoogleTasksApi(google.client, tokens)
    private val placement = TaskPlacement(database, clock, SystemZoneProvider)
    internal val imports = TasksImport(database, store, settings, writer)
    internal val sync =
        GoogleTasksSync(
            database,
            api,
            store,
            settings,
            TaskLinkSync(database, api, store, writer, placement),
            imports,
            TasksUpload(database, api, store, placement, TaskInsertMarker(memory)),
            TasksListMove(database, api, store),
            ProjectLists(database, api, store),
            clock,
        )

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    /** This device syncs, with "inbox" as the default list. */
    internal suspend fun ready(defaultList: Boolean = true) {
        settings.claim()
        use("inbox", isDefault = defaultList)
    }

    internal fun use(list: String, project: String? = null, category: String? = null, isDefault: Boolean = false) =
        store.saveBinding(ListBinding(list, true, project, category, isDefault))

    /** Runs a pass a few minutes after what happened before it. */
    internal suspend fun pass(): TasksReport {
        clock.millis += MINUTE
        return sync.run()
    }

    internal fun task(
        id: String,
        title: String = id,
        notes: String = "",
        due: String? = null,
        estimate: Long? = null,
        parent: String? = null,
        category: String? = null,
    ) {
        database.taskQueries.insert(
            id,
            parent,
            title,
            notes,
            "TODO",
            0,
            0,
            due,
            0,
            null,
            estimate,
            0,
            null,
            clock.millis,
            clock.millis,
            null,
            category,
            "TARGET",
            null,
            null,
        )
    }

    internal fun row(id: String): Task = database.taskQueries.selectById(id).executeAsOne()

    internal fun allTasks(): List<Task> = database.taskQueries.selectTopLevel().executeAsList()

    internal fun edit(id: String, title: String? = null, notes: String? = null, estimate: Long? = null) {
        clock.millis += MINUTE
        val current = row(id)
        database.taskQueries.applyExternal(
            title ?: current.title,
            notes ?: current.notes,
            current.due_date,
            null,
            clock.millis,
            id,
        )
        if (estimate != null) setEstimate(id, estimate)
    }

    /** A task with a duration fixed at 9:00 of a day: on Calendar, not on Google Tasks. */
    internal fun fix(id: String, day: String?) {
        val minute = if (day == null) "NULL" else "540"
        val date = day?.let { "'$it'" } ?: "NULL"
        driver.execute(
            null,
            "UPDATE task SET size = 'TIMED', planned_date = $date, planned_minute = $minute WHERE id = '$id'",
            0,
        )
    }

    /** The copier's link: the task is on Calendar. */
    internal fun onCalendar(id: String, copied: Boolean = true) {
        if (copied) {
            database.googleCopyQueries.upsertCopy("task:$id", "calendar", "hash", clock.millis)
        } else {
            database.googleCopyQueries.markCopyDeleted(clock.millis, "task:$id")
        }
    }

    internal fun project(id: String) {
        driver.execute(
            null,
            "INSERT INTO project(id, name, created_at, updated_at) VALUES ('$id', '$id', 1, 1)",
            0,
        )
    }

    internal fun setProject(taskId: String, projectId: String) {
        driver.execute(null, "UPDATE task SET project_id = '$projectId' WHERE id = '$taskId'", 0)
    }

    internal fun setEstimate(id: String, minutes: Long?) {
        driver.execute(null, "UPDATE task SET estimate_minutes = ${minutes ?: "NULL"} WHERE id = '$id'", 0)
    }

    internal class MemoryStore : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) = values.update { it + (key to value) }
    }

    /** Writes straight to the tables: the real rules are tested in feature/tasks. */
    private inner class DirectWriter : ExternalTaskWriter {
        override suspend fun create(task: ImportedTask): Outcome<Unit> {
            if (database.taskQueries.selectById(task.id).executeAsOneOrNull() == null) {
                task(task.id, task.title, task.notes, task.dueDate, parent = task.parentId, category = task.categoryId)
                if (task.needsReview) database.taskQueries.markForReview(clock.millis, task.id)
                task.projectId?.let { setProject(task.id, it) }
            }
            return Outcome.Success(Unit)
        }

        override suspend fun change(id: String, change: ExternalTaskChange): Outcome<Unit> {
            val current = row(id)
            database.taskQueries.applyExternal(
                change.title ?: current.title,
                change.notes ?: current.notes,
                if (change.dueChanged) change.dueDate else current.due_date,
                null,
                clock.millis,
                id,
            )
            change.completed?.let {
                database.taskQueries.updateState(if (it) "COMPLETED" else "TODO", null, clock.millis, id)
            }
            return Outcome.Success(Unit)
        }

        override suspend fun trash(id: String): Outcome<Unit> {
            database.taskQueries.setDeleted(clock.millis, clock.millis, id)
            return Outcome.Success(Unit)
        }
    }

    internal companion object {
        const val MINUTE = 60_000L
    }
}
