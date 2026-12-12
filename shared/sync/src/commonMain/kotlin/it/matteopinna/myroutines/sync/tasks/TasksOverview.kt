package it.matteopinna.myroutines.sync.tasks

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** A Google list with the user's choices. */
data class TaskListChoiceRow(
    val id: String,
    val title: String,
    val enabled: Boolean,
    val projectId: String?,
    val categoryId: String?,
    val isDefault: Boolean,
)

/** A task found on Google, waiting to be accepted. */
data class WaitingTask(
    val id: String,
    val title: String,
    val listTitle: String,
    val due: String?,
    val isSubtask: Boolean,
    val duplicateOf: String? = null,
    val duplicateTitle: String? = null,
)

/** Values set aside by a merge, in words the settings can show. */
data class TaskClash(
    val taskId: String,
    val title: String,
    val fields: Set<TaskField>,
    val lostTitle: String,
    val lostNotes: String,
    val lostDue: String?,
    val lostCompleted: Boolean,
    /** True when the values set aside were the app's. */
    val fromApp: Boolean,
)

/** A project or category a list can be bound to. */
data class BindingTarget(
    val id: String,
    val name: String,
)

data class BindingTargets(
    val projects: List<BindingTarget> = emptyList(),
    val categories: List<BindingTarget> = emptyList(),
)

/** What the Google Tasks settings show and change. */
class TasksOverview internal constructor(
    private val database: MyRoutinesDatabase,
    private val store: GoogleTaskStore,
    private val imports: TasksImport,
    private val writer: ExternalTaskWriter,
    private val coordinator: TasksCoordinator,
    private val dispatchers: AppDispatchers,
) {
    private val queries get() = database.googleTasksQueries

    fun lists(): Flow<List<TaskListChoiceRow>> =
        combine(
            queries.selectLists().asFlow().mapToList(dispatchers.io),
            queries.selectBindings().asFlow().mapToList(dispatchers.io),
        ) { lists, bindings ->
            val byId = bindings.associateBy { it.id }
            lists.map {
                val binding = byId[it.id]
                TaskListChoiceRow(
                    it.id,
                    it.title,
                    binding?.enabled == 1L,
                    binding?.project_id,
                    binding?.category_id,
                    binding?.is_default == 1L,
                )
            }
        }

    fun waiting(): Flow<List<WaitingTask>> =
        combine(
            queries.selectWaiting().asFlow().mapToList(dispatchers.io),
            queries.selectLists().asFlow().mapToList(dispatchers.io),
        ) { waiting, lists ->
            val names = lists.associate { it.id to it.title }
            waiting.map {
                WaitingTask(
                    it.id,
                    it.title.ifBlank { it.notes },
                    names[it.list_id].orEmpty(),
                    it.due_date,
                    it.parent_google_id != null,
                    it.duplicate_of,
                    it.duplicate_of?.let { googleId ->
                        store
                            .linkByGoogleId(googleId)
                            ?.let { link ->
                                database.taskQueries
                                    .selectById(link.id)
                                    .executeAsOneOrNull()
                                    ?.title
                            }
                    },
                )
            }
        }

    fun clashes(): Flow<List<TaskClash>> =
        queries.selectConflicts().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.mapNotNull { row ->
                val lost = row.conflict?.let(::decodeLost) ?: return@mapNotNull null
                val values = lost.values
                TaskClash(
                    row.id,
                    row.task_title,
                    lost.fields,
                    values.title,
                    values.notes,
                    values.due,
                    values.completed,
                    lost.fromApp,
                )
            }
        }

    fun targets(): Flow<BindingTargets> =
        combine(
            database.projectQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io),
            database.labelQueries
                .selectCategories()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { projects, categories ->
            BindingTargets(
                projects.map { BindingTarget(it.id, it.name) },
                categories.map { BindingTarget(it.id, it.name) },
            )
        }

    suspend fun save(list: TaskListChoiceRow) =
        change {
            store.saveBinding(
                ListBinding(list.id, list.enabled, list.projectId, list.categoryId, list.isDefault && list.enabled),
            )
        }

    suspend fun accept(googleId: String, priority: Int) = change { imports.create(googleId, priority) }

    suspend fun dismiss(googleId: String) = change { imports.dismiss(googleId) }

    suspend fun deleteDuplicate(googleId: String) = change { imports.deleteDuplicate(googleId) }

    /** Puts the values set aside back on the task: the next pass sends them to Google. */
    suspend fun applyLost(taskId: String) =
        change {
            val lost = store.link(taskId)?.conflict?.let(::decodeLost) ?: return@change
            val values = lost.values
            val fields = lost.fields
            writer
                .change(
                    taskId,
                    ExternalTaskChange(
                        title = values.title.takeIf { TaskField.TITLE in fields },
                        notes = values.notes.takeIf { TaskField.NOTES in fields },
                        dueChanged = TaskField.DUE in fields,
                        dueDate = values.due,
                        completed = values.completed.takeIf { TaskField.COMPLETED in fields },
                    ),
                ).orStop()
            store.clearConflict(taskId)
        }

    suspend fun discardLost(taskId: String) = change { store.clearConflict(taskId) }

    private suspend fun change(block: suspend () -> Unit) =
        coordinator.exclusively { withContext(dispatchers.io) { block() } }
}
