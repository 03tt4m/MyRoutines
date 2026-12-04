package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_cycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What one task waits for. */
internal class TaskDependencyActions(
    private val taskId: String,
    private val dependencies: DependencyRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun addPrerequisite(prerequisite: Task) {
        scope.launch {
            val outcome = dependencies.add(taskId, prerequisite.id)
            val error = (outcome as? Outcome.Failure)?.error
            if (error is AppError.Validation && error.field == SqlDependencyRepository.FIELD_CYCLE) {
                queue.send(UserMessage(Res.string.deps_cycle))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun setDependencyKind(link: DependencyLink, kind: DependencyKind) {
        scope.launch { queue.reportFailure(dependencies.setKind(link.id, kind)) }
    }

    fun setDependencyOperator(operator: DependencyOperator) {
        scope.launch { queue.reportFailure(dependencies.setOperator(taskId, operator)) }
    }

    /** Replaces the nested dependency tree; null goes back to the flat prerequisites. */
    fun setDependencyTree(node: DependencyNode?) {
        scope.launch { dependencies.saveTree(taskId, node) }
    }

    fun removeDependency(link: DependencyLink) {
        scope.launch { queue.reportFailure(dependencies.remove(link.id)) }
    }
}
