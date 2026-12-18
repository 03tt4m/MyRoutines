package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock
import kotlin.time.Instant

/** Overlap between two downloads, for clocks that disagree: applying a change twice changes nothing. */
private const val MARGIN_MS = 5 * 60 * 1000L

/** One pass with Google Tasks (ADR 0016): lists, changes from Google, linked tasks, imports, new tasks. */
internal class GoogleTasksSync(
    private val database: MyRoutinesDatabase,
    private val api: GoogleTasksApi,
    private val store: GoogleTaskStore,
    private val settings: TasksSettings,
    private val links: TaskLinkSync,
    private val imports: TasksImport,
    private val upload: TasksUpload,
    private val moves: TasksListMove,
    private val projectLists: ProjectLists,
    private val clock: Clock,
) {
    private val queries get() = database.googleTasksQueries

    suspend fun run(distributedWriter: Boolean = false): TasksReport {
        val started = clock.now().toEpochMilliseconds()
        store.replaceLists(api.lists())
        if (!distributedWriter && !settings.isActive()) return TasksReport(0, 0, 0, active = false)
        store.enableNewLists()
        projectLists.run()
        val enabled =
            store
                .bindings()
                .filter { it.enabled }
                .map { it.listId }
                .toSet()
        val lists = queries.selectLists().executeAsList().filter { it.id in enabled }
        val changes = lists.associate { list -> list.id to api.tasks(list.id, list.updated_min).associateBy { it.id } }
        val tally = TasksTally()
        upload.reconcile(changes.values.flatMap { it.values })
        // Taken before a move gives a task a new id: what was linked is not new in this pass.
        val linked = store.links().map { it.google_id }.toSet()
        // Parents first: a subtask follows what happened to its parent.
        store
            .links()
            .filter { it.list_id in changes }
            .sortedBy { isSubtask(it.id) }
            .forEach { links.run(it, changes.getValue(it.list_id)[it.google_id], tally) }
        moves.run(changes.keys, tally)
        changes.forEach { (listId, tasks) ->
            tasks.values
                .filter { it.id !in linked && store.linkByGoogleId(it.id) == null }
                .sortedBy { it.parentId != null }
                .forEach { imports.receive(listId, it, tally) }
        }
        imports.flagLinkedDuplicates()
        imports.acceptAll(tally)
        upload.run(changes.keys, changes.values.flatMap { it.values }, tally)
        // Only now: a pass that stopped halfway downloads the same changes again.
        val since = Instant.fromEpochMilliseconds(started - MARGIN_MS).toString()
        changes.keys.forEach { queries.setListUpdatedMin(since, it) }
        return tally.report()
    }

    private fun isSubtask(taskId: String): Boolean =
        database.taskQueries
            .selectById(taskId)
            .executeAsOneOrNull()
            ?.parent_id != null
}
