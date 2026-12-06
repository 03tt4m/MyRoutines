package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.automation.AutomationChoice
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** The automation actions on tasks: create one for today, put one in today's plan (ADR 0023). */
internal class TaskAutomationHandler(
    private val tasks: TaskRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : AutomationActionHandler {
    override val types = setOf(AutomationActionType.CREATE_TASK, AutomationActionType.PLAN_TASK)

    override fun choices(type: AutomationActionType): Flow<List<AutomationChoice>> =
        if (type == AutomationActionType.PLAN_TASK) {
            tasks.observeTopLevel().map { list ->
                list.filter { it.state.isOpen }.map { AutomationChoice(it.id, it.title) }
            }
        } else {
            flowOf(emptyList())
        }

    override suspend fun run(action: AutomationAction): Outcome<Unit> {
        val today = clock.today(zones.current())
        return when (action.type) {
            AutomationActionType.CREATE_TASK -> {
                when (val created = tasks.create(TaskDetails(title = action.text, plannedDate = today))) {
                    is Outcome.Success -> Outcome.Success(Unit)
                    is Outcome.Failure -> created
                }
            }

            AutomationActionType.PLAN_TASK -> {
                val task = tasks.observeTask(action.targetId).first()
                if (task == null) {
                    Outcome.Failure(AppError.NotFound("task", action.targetId))
                } else {
                    tasks.updateDetails(task.id, task.details().copy(plannedDate = today))
                }
            }

            else -> {
                Outcome.Success(Unit)
            }
        }
    }
}
