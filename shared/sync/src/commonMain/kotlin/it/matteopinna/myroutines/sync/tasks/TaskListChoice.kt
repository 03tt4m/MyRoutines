package it.matteopinna.myroutines.sync.tasks

/**
 * The list a new task goes to (ADR 0016): the one bound to its project, then to its category, then the default.
 * Null when none applies: the task stays in the app. Only enabled lists among [present] count.
 */
internal fun chooseList(
    bindings: List<ListBinding>,
    present: Set<String>,
    projectId: String?,
    categoryId: String?,
): String? {
    val usable = bindings.filter { it.enabled && it.listId in present }.sortedBy { it.listId }
    val match =
        usable.firstOrNull { projectId != null && it.projectId == projectId }
            ?: usable.firstOrNull { categoryId != null && it.categoryId == categoryId }
            ?: usable.firstOrNull { it.isDefault }
    return match?.listId
}
