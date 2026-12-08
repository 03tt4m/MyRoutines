package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState

/** The tasks of one project of the family. */
data class FamilyTasks(
    val project: Project,
    val open: List<Task>,
    val done: List<Task>,
)

/** A project together with everything inside it, at any depth. */
data class ProjectFamily(
    val groups: List<FamilyTasks>,
    val subprojects: Int,
    val closedSubprojects: Int,
) {
    val open: Int get() = groups.sumOf { it.open.size }
    val done: Int get() = groups.sumOf { it.done.size }
}

/** [members] is the project first and then its descendants; cancelled and archived tasks are left out. */
fun projectFamily(members: List<Project>, tasks: List<List<Task>>): ProjectFamily {
    val groups =
        members.zip(tasks) { project, list ->
            FamilyTasks(
                project = project,
                open = list.filter { it.state.isOpen },
                done = list.filter { it.state == TaskState.COMPLETED },
            )
        }
    val inside = members.drop(1)
    return ProjectFamily(groups, inside.size, inside.count { !it.state.isOpen })
}

/**
 * True when it makes sense to propose closing: the project is open, something was completed, nothing is left
 * to do and no sub-project is still open.
 */
fun readyToClose(project: Project, overview: ProjectOverview, subprojects: List<Project>): Boolean =
    project.state.isOpen && overview.health == ProjectHealth.DONE && subprojects.none { it.state.isOpen }
