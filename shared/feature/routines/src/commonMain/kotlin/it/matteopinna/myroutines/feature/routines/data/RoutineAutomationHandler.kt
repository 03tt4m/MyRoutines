package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.automation.AutomationChoice
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The automation action that starts a routine in its usual variant (ADR 0023). */
internal class RoutineAutomationHandler(
    private val routines: RoutineRepository,
    private val runs: RunRepository,
) : AutomationActionHandler {
    override val types = setOf(AutomationActionType.START_ROUTINE)

    override fun choices(type: AutomationActionType): Flow<List<AutomationChoice>> =
        if (type == AutomationActionType.START_ROUTINE) {
            routines.observeAll().map { list -> list.map { AutomationChoice(it.id, it.title) } }
        } else {
            flowOf(emptyList())
        }

    override suspend fun run(action: AutomationAction): Outcome<Unit> {
        val routine =
            routines.observe(action.targetId).first()
                ?: return Outcome.Failure(AppError.NotFound("routine", action.targetId))
        return runs.start(routine.id, routine.defaultVariant).map { }
    }
}
