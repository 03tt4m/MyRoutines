package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_already_running
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What the Planner does with the day's routines: remember a variant for the day, or start one. */
internal class PlannerRoutineCommands(
    private val source: PlannerSource,
    private val routines: RoutineSignals,
    private val state: StateFlow<PlannerUiState?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun selectVariant(day: LocalDate, routineId: String, variant: RoutineVariant) {
        val defaultVariant =
            state.value
                ?.routines
                ?.firstOrNull { it.advice.routine.routineId == routineId }
                ?.advice
                ?.routine
                ?.defaultVariant
        val value = if (variant == defaultVariant) null else variant
        scope.launch { source.setRoutineVariant(day, routineId, value) }
    }

    fun start(routineId: String, variant: RoutineVariant, onStarted: (String) -> Unit) {
        scope.launch {
            when (val outcome = routines.start(routineId, variant)) {
                is Outcome.Success -> {
                    onStarted(outcome.value)
                }

                is Outcome.Failure -> {
                    if (outcome.error is AppError.Conflict) {
                        queue.send(UserMessage(Res.string.planner_routine_already_running))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }
}
