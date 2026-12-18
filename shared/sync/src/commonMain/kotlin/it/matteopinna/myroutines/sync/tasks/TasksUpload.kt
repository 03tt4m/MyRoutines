package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task

/** Sends to Google the open tasks without duration that are not there yet (ADR 0016), parents first. */
internal class TasksUpload(
    private val database: MyRoutinesDatabase,
    private val api: GoogleTasksApi,
    private val store: GoogleTaskStore,
    private val placement: TaskPlacement,
    private val marker: TaskInsertMarker,
) {
    /**
     * A task whose request was cut short may be on Google without a link: it is linked here, before the import
     * brings it back as a new task and before it is sent a second time.
     */
    suspend fun reconcile(remoteTasks: List<RemoteTask>) {
        val entry = marker.pending() ?: return
        marker.clear()
        if (store.link(entry.taskId) != null) return
        val wanted = entry.snapshot
        val found =
            remoteTasks.firstOrNull { remote ->
                !remote.deleted &&
                    store.linkByGoogleId(remote.id) == null &&
                    remote.fields.title.trim() == wanted.title.trim() &&
                    remote.fields.notes.trim() == wanted.notes.trim() &&
                    remote.fields.due == wanted.due
            } ?: return
        store.saveLink(entry.taskId, entry.listId, found.id, wanted)
    }

    suspend fun run(present: Set<String>, tally: TasksTally) = run(present, emptyList(), tally)

    suspend fun run(present: Set<String>, remoteTasks: List<RemoteTask>, tally: TasksTally) {
        val bindings = store.bindings()
        var ownList: String? = null
        var asked = false

        // Asked only when some task has no other list to go to.
        suspend fun fallback(): String? {
            if (!asked) {
                asked = true
                ownList = api.defaultListId()?.takeIf { id -> bindings.any { it.listId == id && it.enabled } }
            }
            return ownList?.takeIf { it in present }
        }
        database.taskQueries.selectForGoogleTasks().executeAsList().forEach { task ->
            if (store.link(task.id) != null || placement.isOnCalendar(task)) return@forEach
            if (alreadyExistsRemotely(task, remoteTasks)) return@forEach
            val unlisted = task.parent_id == null && task.project_id == null && task.category_id == null
            val place =
                placeOf(task, bindings, present)
                    ?: fallback()?.takeIf { unlisted }?.let { Place(it, null) }
                    ?: return@forEach
            val fields = placement.snapshot(task)
            marker.start(TaskInsertMarker.Entry(task.id, place.listId, fields))
            val created = api.insert(place.listId, fields, place.parentGoogleId)
            store.saveLink(task.id, place.listId, created.id, fields)
            marker.clear()
            tally.sent++
        }
    }

    private data class Place(
        val listId: String,
        val parentGoogleId: String?,
    )

    private fun alreadyExistsRemotely(task: Task, remoteTasks: List<RemoteTask>): Boolean {
        val key = taskIdentityKey(task.title, task.due_date) ?: return false
        return remoteTasks.any { remote ->
            !remote.deleted && !remote.fields.completed &&
                taskIdentityKey(remote.fields.title, remote.fields.due) == key
        }
    }

    private fun placeOf(task: Task, bindings: List<ListBinding>, present: Set<String>): Place? {
        val parentId =
            task.parent_id
                ?: return chooseList(bindings, present, task.project_id, task.category_id)?.let { Place(it, null) }
        val parent = database.taskQueries.selectById(parentId).executeAsOneOrNull() ?: return null
        if (parent.parent_id != null || parent.deleted_at != null || placement.isOnCalendar(parent)) return null
        val link = store.link(parentId) ?: return null
        val usable = bindings.any { it.listId == link.list_id && it.enabled } && link.list_id in present
        return if (usable) Place(link.list_id, link.google_id) else null
    }
}
