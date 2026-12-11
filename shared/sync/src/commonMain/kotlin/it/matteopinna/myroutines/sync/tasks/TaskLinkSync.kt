package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.database.Google_task_link
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task

/** Brings one linked task and its Google twin to agree (ADR 0016). */
internal class TaskLinkSync(
    private val database: MyRoutinesDatabase,
    private val api: GoogleTasksApi,
    private val store: GoogleTaskStore,
    private val writer: ExternalTaskWriter,
    private val placement: TaskPlacement,
) {
    /** [remote] is what the download brought for this link; null when Google reports no change. */
    suspend fun run(link: Google_task_link, remote: RemoteTask?, report: TasksTally) {
        val task = database.taskQueries.selectById(link.id).executeAsOneOrNull()
        if (task == null) {
            // Not here yet (cloud sync behind) is no reason to delete; deleted for good is.
            if (isPurged("task", link.id)) deleteOnGoogle(link, remote, report)
            return
        }
        when {
            task.deleted_at != null || placement.isOnCalendar(task) -> deleteOnGoogle(link, remote, report)
            !followsParent(task) -> if (parentIsKnown(task)) deleteOnGoogle(link, remote, report)
            remote?.deleted == true -> trashHere(link, report)
            else -> merge(link, task, remote, report)
        }
    }

    private suspend fun merge(link: Google_task_link, task: Task, remote: RemoteTask?, report: TasksTally) {
        val app = placement.snapshot(task)
        val base = decodeSnapshot(link.base) ?: remote?.fields ?: app
        val google = remote?.fields ?: base
        val appNewer = task.updated_at >= (remote?.updatedAt ?: 0)
        // Google titles may be empty, the app's may not: an empty one never wins.
        val merged = mergeTask(base, app, google.copy(title = google.title.ifBlank { base.title }), appNewer)
        val result = merged.result
        if (result != google) {
            if (!api.patch(link.list_id, link.google_id, result)) {
                store.removeLink(link.id)
                return
            }
            report.sent++
        }
        val change = changeFor(app, result)
        if (!change.isEmpty) {
            writer.change(task.id, change).orStop()
            report.received++
        }
        val lost = merged.lost?.withFullText(task)
        if (lost != null) report.conflicts++
        if (result != base || lost != null) {
            store.saveLink(link.id, link.list_id, link.google_id, result, lost?.encode() ?: link.conflict)
        }
    }

    private suspend fun deleteOnGoogle(link: Google_task_link, remote: RemoteTask?, report: TasksTally) {
        if (remote?.deleted != true) {
            api.delete(link.list_id, link.google_id)
            report.sent++
        }
        store.removeLink(link.id)
    }

    private suspend fun trashHere(link: Google_task_link, report: TasksTally) {
        writer.trash(link.id).orStop()
        store.removeLink(link.id)
        report.received++
    }

    /** A subtask stays on Google only under a top-level parent that is there too. */
    private fun followsParent(task: Task): Boolean {
        val parentId = task.parent_id ?: return true
        val parent = database.taskQueries.selectById(parentId).executeAsOneOrNull() ?: return false
        return parent.parent_id == null && parent.deleted_at == null && !placement.isOnCalendar(parent) &&
            store.link(parentId) != null
    }

    private fun parentIsKnown(task: Task): Boolean {
        val parentId = task.parent_id ?: return true
        return database.taskQueries.selectById(parentId).executeAsOneOrNull() != null || isPurged("task", parentId)
    }

    private fun isPurged(table: String, id: String): Boolean =
        database.purgedRowQueries.exists("$table/$id").executeAsOne()
}

private fun changeFor(app: TaskSnapshot, result: TaskSnapshot): ExternalTaskChange =
    ExternalTaskChange(
        title = result.title.takeIf { it != app.title },
        notes = result.notes.takeIf { it != app.notes },
        dueChanged = result.due != app.due,
        dueDate = result.due,
        completed = result.completed.takeIf { it != app.completed },
    )

/** The app's own text, when it loses, is kept whole and not cut to Google's limits. */
private fun LostValues.withFullText(task: Task): LostValues =
    if (fromApp) copy(values = values.copy(title = task.title, notes = task.notes)) else this
