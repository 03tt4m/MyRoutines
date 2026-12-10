package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_saved
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** Writes the proposal of the day to the calendar, replacing the Planner's earlier blocks from now on. */
internal class PlanWriter(
    private val events: EventRepository,
    private val zones: ZoneProvider,
    private val state: StateFlow<PlannerUiState?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun write(done: StringResource = Res.string.planner_saved, onStored: suspend (LocalDate) -> Unit = {}) {
        val current = state.value ?: return
        if (!current.canPlan) return
        val blocks = current.toPlannerEvents(zones.current())
        scope.launch {
            val outcome = events.replacePlannerBlocks(current.day, plannerStartMinute(current.day, current.now), blocks)
            if (outcome is Outcome.Success) {
                onStored(current.today)
                queue.send(UserMessage(done))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }
}
