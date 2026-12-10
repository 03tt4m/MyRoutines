package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.database.Google_task_pending
import it.matteopinna.myroutines.database.MyRoutinesDatabase

/** Tasks Google has and the app does not know: linked to a twin, kept waiting or created (ADR 0016). */
class TasksImport internal constructor(
    private val database: MyRoutinesDatabase,
    private val store: GoogleTaskStore,
    private val settings: TasksSettings,
    private val writer: ExternalTaskWriter,
) {
    private val queries get() = database.googleTasksQueries

    /** One task of [listId] without a live or removed link. */
    internal suspend fun receive(listId: String, remote: RemoteTask, tally: TasksTally) {
        val fields = remote.fields
        val empty = fields.title.isBlank() && fields.notes.isBlank()
        if (remote.deleted || fields.completed || empty) {
            queries.deletePending(remote.id)
            return
        }
        val twin = twinOf(remote)
        if (twin != null) {
            store.saveLink(twin, listId, remote.id, fields)
            queries.deletePending(remote.id)
            return
        }
        val dismissed = queries.selectPending(remote.id).executeAsOneOrNull()?.dismissed ?: 0
        queries.insertPending(
            remote.id,
            listId,
            remote.parentId,
            fields.title,
            fields.notes,
            fields.due,
            remote.updatedAt,
            dismissed,
        )
    }

    /** Without confirmation every waiting task becomes a task at once, parents first. */
    internal suspend fun acceptAll(tally: TasksTally) {
        if (settings.confirms()) return
        queries.selectWaiting().executeAsList().forEach {
            if (create(it.id, priority = 0)) tally.received++
        }
    }

    /** Turns the waiting task [googleId] into a task, its waiting parent first. False when it is not waiting. */
    suspend fun create(googleId: String, priority: Int): Boolean {
        val waiting = queries.selectPending(googleId).executeAsOneOrNull() ?: return false
        val parentId = parentFor(waiting)
        val binding = store.bindings().firstOrNull { it.listId == waiting.list_id }
        val id = UuidV7Generator.derived(0, "google-task:$googleId")
        val title =
            waiting.title.ifBlank {
                waiting.notes
                    .trim()
                    .lineSequence()
                    .first()
            }
        writer
            .create(
                ImportedTask(
                    id = id,
                    parentId = parentId,
                    title = title,
                    notes = waiting.notes,
                    dueDate = waiting.due_date,
                    projectId = binding?.projectId?.takeIf(::projectExists),
                    categoryId = binding?.categoryId?.takeIf(::categoryExists),
                    priority = priority,
                    needsReview = true,
                ),
            ).orStop()
        store.saveLink(id, waiting.list_id, googleId, TaskSnapshot(waiting.title, waiting.notes, waiting.due_date))
        queries.deletePending(googleId)
        return true
    }

    fun dismiss(googleId: String) = queries.dismissPending(googleId)

    private suspend fun parentFor(waiting: Google_task_pending): String? {
        val googleParent = waiting.parent_google_id ?: return null
        if (queries.selectPending(googleParent).executeAsOneOrNull()?.dismissed == 0L) create(googleParent, 0)
        return store.linkByGoogleId(googleParent)?.takeIf { it.deleted_at == null }?.id
    }

    /**
     * An open task without duration and without a link that says the same, in the same place: the same task (no
     * duplicates). A subtask matches only under the linked twin of Google's parent: anywhere else the next pass
     * would take it off Google.
     */
    private fun twinOf(remote: RemoteTask): String? =
        database.taskQueries
            .selectForGoogleTasks()
            .executeAsList()
            .firstOrNull { task ->
                task.snapshot() == remote.fields && store.link(task.id) == null &&
                    task.parent_id?.let { store.link(it)?.google_id } == remote.parentId &&
                    (task.parent_id == null) == (remote.parentId == null)
            }?.id

    private fun projectExists(id: String): Boolean =
        database.projectQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.let { it.deleted_at == null } == true

    private fun categoryExists(id: String): Boolean =
        database.labelQueries
            .selectCategories()
            .executeAsList()
            .any { it.id == id }
}
