package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.Google_task_link
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.toLong
import kotlin.time.Clock

private const val BINDING = "google_task_binding"
private const val LINK = "google_task_link"

/** Writes of the Google Tasks tables; the synced ones enter the sync queue in the same transaction. */
internal class GoogleTaskStore(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
) {
    private val queries get() = database.googleTasksQueries

    fun bindings(): List<ListBinding> =
        queries.selectBindings().executeAsList().map {
            ListBinding(it.id, it.enabled == 1L, it.project_id, it.category_id, it.is_default == 1L)
        }

    /** Saves the choices for a list; only one list stays the default. */
    fun saveBinding(binding: ListBinding) {
        database.transaction {
            if (binding.isDefault) {
                bindings()
                    .filter { it.isDefault && it.listId != binding.listId }
                    .forEach { writeBinding(it.copy(isDefault = false)) }
            }
            writeBinding(binding)
        }
    }

    /** A list the user never chose about is in use; one switched off keeps its row and stays off. */
    fun enableNewLists() {
        database.transaction {
            val known = bindings().map { it.listId }.toSet()
            queries
                .selectLists()
                .executeAsList()
                .filter { it.id !in known }
                .forEach { writeBinding(ListBinding(it.id, true, null, null, false)) }
        }
    }

    /** Remembers a list just created on Google. */
    fun addList(list: RemoteTaskList) {
        if (queries.selectList(list.id).executeAsOneOrNull() == null) queries.insertList(list.id, list.title)
    }

    /** Keeps the cache of the account's lists in step with Google. */
    fun replaceLists(lists: List<RemoteTaskList>) {
        database.transaction {
            val known =
                queries
                    .selectLists()
                    .executeAsList()
                    .map { it.id }
                    .toSet()
            lists.forEach {
                if (it.id in known) queries.renameList(it.title, it.id) else queries.insertList(it.id, it.title)
            }
            val present = lists.map { it.id }.toSet()
            (known - present).forEach { queries.deleteList(it) }
            if (present.isNotEmpty()) forgetGoneLists(present)
        }
    }

    /**
     * A list deleted on Google (or of another account, after a restore): its tasks are sent again and its project
     * or category gets a new list (Matteo's choice of 2026-12-19, E-A3-4).
     */
    private fun forgetGoneLists(present: Set<String>) {
        links().filter { it.list_id !in present }.forEach { removeLink(it.id) }
        bindings()
            .filter { it.listId !in present && (it.projectId != null || it.categoryId != null || it.isDefault) }
            .forEach { writeBinding(it.copy(projectId = null, categoryId = null, isDefault = false)) }
    }

    fun links(): List<Google_task_link> = queries.selectLinks().executeAsList()

    fun link(taskId: String): Google_task_link? =
        queries.selectLink(taskId).executeAsOneOrNull()?.takeIf { it.deleted_at == null }

    fun linkByGoogleId(googleId: String): Google_task_link? =
        queries
            .selectLinkByGoogleId(
                googleId,
            ).executeAsOneOrNull()

    /** Creates or replaces the link of [taskId], also over a removed one. */
    fun saveLink(taskId: String, listId: String, googleId: String, base: TaskSnapshot, conflict: String? = null) {
        database.transaction {
            val now = now()
            if (queries.selectLink(taskId).executeAsOneOrNull() == null) {
                queries.insertLink(taskId, listId, googleId, base.encode(), conflict, now, now)
            } else {
                queries.updateLink(listId, googleId, base.encode(), conflict, now, null, taskId)
            }
            recordLink(taskId)
        }
    }

    fun removeLink(taskId: String) = rewrite(taskId) { it.copy(conflict = null, deleted_at = now()) }

    fun clearConflict(taskId: String) = rewrite(taskId) { it.copy(conflict = null) }

    private fun rewrite(taskId: String, change: (Google_task_link) -> Google_task_link) {
        database.transaction {
            val next = change(link(taskId) ?: return@transaction)
            queries.updateLink(next.list_id, next.google_id, next.base, next.conflict, now(), next.deleted_at, taskId)
            recordLink(taskId)
        }
    }

    private fun writeBinding(binding: ListBinding) {
        val now = now()
        val enabled = binding.enabled.toLong()
        val isDefault = binding.isDefault.toLong()
        if (queries.selectBinding(binding.listId).executeAsOneOrNull() == null) {
            queries.insertBinding(binding.listId, enabled, binding.projectId, binding.categoryId, isDefault, now, now)
        } else {
            queries.updateBinding(enabled, binding.projectId, binding.categoryId, isDefault, now, binding.listId)
        }
        val row = queries.selectBinding(binding.listId).executeAsOne()
        outbox.record(BINDING, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    private fun recordLink(taskId: String) {
        val row = queries.selectLink(taskId).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(LINK, row.id, row.version, operation, "", 1L)
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
