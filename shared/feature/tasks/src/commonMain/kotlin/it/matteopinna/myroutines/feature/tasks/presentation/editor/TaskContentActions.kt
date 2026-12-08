package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** New subtasks and tags of one task. */
internal class TaskContentActions(
    private val taskId: String,
    private val repository: TaskRepository,
    private val labels: LabelRepository,
    private val task: StateFlow<Task?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun addSubtask(title: String) {
        if (title.isBlank()) return
        scope.launch { queue.reportFailure(repository.create(TaskDetails(title = title), parentId = taskId)) }
    }
}
