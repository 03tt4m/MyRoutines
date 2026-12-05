package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.milestone_error_title
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The milestones of the project page and the tasks added under them; saved as they change. */
internal class ProjectMilestoneActions(
    private val projectId: String,
    private val tasks: TaskRepository,
    private val details: ProjectDetailsRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val isNew: Boolean get() = projectId.isBlank()

    fun addTask(title: String, milestoneId: String?) {
        if (title.isBlank() || isNew) return
        scope.launch {
            queue.reportFailure(
                tasks.create(TaskDetails(title = title, projectId = projectId, milestoneId = milestoneId)),
            )
        }
    }

    fun addMilestone(title: String) = saveMilestone(ProjectMilestone(id = "", projectId = projectId, title = title))

    fun saveMilestone(milestone: ProjectMilestone) {
        if (isNew) return
        scope.launch {
            when (val outcome = details.saveMilestone(milestone)) {
                is Outcome.Failure -> {
                    if (outcome.error is AppError.Validation) {
                        queue.send(UserMessage(Res.string.milestone_error_title))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }

                is Outcome.Success<*> -> {}
            }
        }
    }

    fun setReached(milestone: ProjectMilestone, reached: Boolean) {
        scope.launch { queue.reportFailure(details.setReached(milestone.id, reached)) }
    }

    fun deleteMilestone(milestone: ProjectMilestone) {
        scope.launch { queue.reportFailure(details.deleteMilestone(milestone.id)) }
    }
}
