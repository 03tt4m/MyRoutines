package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Project
import kotlin.time.Instant

/** What happened to a project (spec §3 Projects "template/history"). */
enum class ProjectEventKind {
    CREATED,
    RENAMED,
    STATE,
    PRIORITY,
    START,
    DUE,
    PARENT,
    MILESTONE_ADDED,
    MILESTONE_REACHED,
    MILESTONE_REOPENED,
    MILESTONE_REMOVED,

    /** Read from the tasks themselves, never stored as an event. */
    TASK_COMPLETED,
    ;

    companion object {
        fun fromStorage(value: String): ProjectEventKind? = entries.firstOrNull { it.name == value }
    }
}

/**
 * One line of the history. Values are stored as written: state names, priority levels, ISO days, project names,
 * milestone or task titles; [newValue] of CREATED is the template the project came from, if any.
 */
data class ProjectHistoryItem(
    val kind: ProjectEventKind,
    val at: Instant,
    val oldValue: String? = null,
    val newValue: String? = null,
)

/** A change between the stored project and the one being saved, as the history keeps it. */
data class ProjectChange(
    val kind: ProjectEventKind,
    val oldValue: String?,
    val newValue: String?,
)

/** The changes the history records; [parentName] turns a parent id into the name shown later. */
fun projectChanges(old: Project, new: Project, parentName: (String?) -> String?): List<ProjectChange> =
    buildList {
        if (old.name.trim() != new.name.trim()) add(ProjectChange(ProjectEventKind.RENAMED, old.name, new.name.trim()))
        if (old.state != new.state) add(ProjectChange(ProjectEventKind.STATE, old.state.name, new.state.name))
        if (old.priority != new.priority) {
            add(ProjectChange(ProjectEventKind.PRIORITY, old.priority.level.toString(), new.priority.level.toString()))
        }
        if (old.startDate != new.startDate) {
            add(ProjectChange(ProjectEventKind.START, old.startDate?.toString(), new.startDate?.toString()))
        }
        if (old.dueDate != new.dueDate) {
            add(ProjectChange(ProjectEventKind.DUE, old.dueDate?.toString(), new.dueDate?.toString()))
        }
        if (old.parentId != new.parentId) {
            add(ProjectChange(ProjectEventKind.PARENT, parentName(old.parentId), parentName(new.parentId)))
        }
    }

/** Stored events and completed tasks in one list, newest first, at most [limit] lines. */
fun projectHistory(
    events: List<ProjectHistoryItem>,
    completed: List<Pair<String, Instant>>,
    limit: Int,
): List<ProjectHistoryItem> =
    (
        events +
            completed.map { (title, at) ->
                ProjectHistoryItem(ProjectEventKind.TASK_COMPLETED, at, newValue = title)
            }
    ).sortedByDescending { it.at }
        .take(limit)

/** A project with how deep it sits in the tree, for the list. */
data class NestedProject(
    val project: Project,
    val depth: Int,
)

/**
 * Parents before their children, siblings in their own order. A project whose parent is missing (deleted, or
 * not in [projects]) shows at the top level, so nothing disappears.
 */
fun nested(projects: List<Project>): List<NestedProject> {
    val ids = projects.map { it.id }.toSet()
    val children = projects.groupBy { it.parentId?.takeIf { parent -> parent in ids } }
    val result = mutableListOf<NestedProject>()
    val seen = mutableSetOf<String>()

    fun visit(project: Project, depth: Int) {
        if (!seen.add(project.id)) return
        result += NestedProject(project, depth)
        children[project.id].orEmpty().forEach { visit(it, depth + 1) }
    }
    children[null].orEmpty().forEach { visit(it, 0) }
    // A loop left by two offline moves has no root: show what is left at the top.
    projects.filter { it.id !in seen }.forEach { visit(it, 0) }
    return result
}

/** Ids of the projects inside [projectId], at any depth. */
fun descendantsOf(projectId: String, projects: List<Project>): Set<String> {
    val children = projects.groupBy { it.parentId }
    val found = mutableSetOf<String>()
    val queue = ArrayDeque(listOf(projectId))
    while (queue.isNotEmpty()) {
        children[queue.removeFirst()].orEmpty().forEach { if (found.add(it.id)) queue += it.id }
    }
    return found - projectId
}

/** Where [projectId] can move: any project that is neither itself nor inside it. */
fun parentCandidates(projectId: String, projects: List<Project>): List<Project> {
    val excluded = descendantsOf(projectId, projects) + projectId
    return projects.filter { it.id !in excluded }
}
