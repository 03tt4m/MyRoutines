package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.Google_task_link
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task

/**
 * Takes a task already on Google into the list of its project (ADR 0016). Only top-level open tasks without
 * subtasks on Google: what a move does to subtasks is not documented.
 */
internal class TasksListMove(
    private val database: MyRoutinesDatabase,
    private val api: GoogleTasksApi,
    private val store: GoogleTaskStore,
) {
    suspend fun run(present: Set<String>, tally: TasksTally) {
        val bound =
            store
                .bindings()
                .filter { it.enabled && it.listId in present && it.projectId != null }
                .sortedBy { it.listId }
        if (bound.isEmpty()) return
        store.links().filter { it.list_id in present }.forEach { link ->
            val task = movable(link) ?: return@forEach
            val lists = bound.filter { it.projectId == task.project_id }.map { it.listId }
            if (lists.isEmpty() || link.list_id in lists) return@forEach
            val moved = api.move(link.list_id, link.google_id, lists.first()) ?: return@forEach
            val base = decodeSnapshot(link.base) ?: task.snapshot()
            store.saveLink(link.id, lists.first(), moved, base, link.conflict)
            tally.sent++
        }
    }

    private fun movable(link: Google_task_link): Task? =
        database.taskQueries
            .selectById(link.id)
            .executeAsOneOrNull()
            ?.takeIf { it.project_id != null && it.parent_id == null && it.deleted_at == null }
            ?.takeIf { !it.snapshot().completed && !hasSubtasksOnGoogle(it.id) }

    private fun hasSubtasksOnGoogle(taskId: String): Boolean =
        database.taskQueries
            .selectChildren(taskId)
            .executeAsList()
            .any { store.link(it.id) != null }
}
