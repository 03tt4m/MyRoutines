package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState

/**
 * The project's open tasks split by [grouping]: by milestone in the milestones' order (tasks without one
 * last), by state in workflow order, or all together. Closed tasks are not here: the screen lists them apart.
 */
fun projectTaskSections(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    grouping: ProjectTaskGrouping,
): List<ProjectTaskSection> {
    val open = tasks.filter { it.state.isOpen }
    return when (grouping) {
        ProjectTaskGrouping.NONE -> {
            listOfNotNull(open.takeIf { it.isNotEmpty() }?.let { ProjectTaskSection(tasks = it) })
        }

        ProjectTaskGrouping.STATE -> {
            TaskState.entries.mapNotNull { state ->
                open
                    .filter { it.state == state }
                    .takeIf { it.isNotEmpty() }
                    ?.let { ProjectTaskSection(state = state, tasks = it) }
            }
        }

        ProjectTaskGrouping.MILESTONE -> {
            val known = milestones.mapTo(mutableSetOf()) { it.id }
            val byMilestone = open.groupBy { task -> task.milestoneId?.takeIf { it in known } }
            milestones.mapNotNull { milestone ->
                byMilestone[milestone.id]?.let { ProjectTaskSection(milestone = milestone, tasks = it) }
            } + listOfNotNull(byMilestone[null]?.let { ProjectTaskSection(tasks = it) })
        }
    }
}
