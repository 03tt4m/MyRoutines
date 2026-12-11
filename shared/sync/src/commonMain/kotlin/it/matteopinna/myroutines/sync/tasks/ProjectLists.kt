package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.MyRoutinesDatabase

/**
 * Every project with open tasks has a Google list with its name: one that already has the name and no other
 * use is taken, otherwise a new one is created. What the user bound by hand is left as it is.
 */
internal class ProjectLists(
    private val database: MyRoutinesDatabase,
    private val api: GoogleTasksApi,
    private val store: GoogleTaskStore,
) {
    suspend fun run() {
        val bound = store.bindings().mapNotNullTo(mutableSetOf()) { it.projectId }
        val needed =
            database.taskQueries
                .selectForGoogleTasks()
                .executeAsList()
                .filter { it.parent_id == null }
                .mapNotNull { it.project_id }
                .distinct()
                .filter { it !in bound }
        needed.forEach { projectId ->
            val project = database.projectQueries.selectById(projectId).executeAsOneOrNull() ?: return@forEach
            if (project.deleted_at != null || project.name.isBlank()) return@forEach
            val free = freeListNamed(project.name) ?: api.insertList(project.name).also(store::addList).id
            store.saveBinding(ListBinding(free, enabled = true, projectId = projectId))
        }
    }

    /** A list with this name that is not bound to anything yet. */
    private fun freeListNamed(name: String): String? {
        val used = store.bindings().filter { it.projectId != null || it.categoryId != null || it.isDefault }
        return database.googleTasksQueries
            .selectLists()
            .executeAsList()
            .firstOrNull { list -> list.title.equals(name, ignoreCase = true) && used.none { it.listId == list.id } }
            ?.id
    }
}
