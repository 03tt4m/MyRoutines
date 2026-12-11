package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.AutoTrips
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_placed
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_done
import it.matteopinna.myroutines.feature.calendar.resources.planner_unplaced
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The times the user gives to tasks from the Planner: each one is fixed and never moved by it (ADR 0046). */
internal class PlannerSchedule(
    private val source: PlannerSource,
    private val events: EventRepository,
    private val state: StateFlow<PlannerUiState?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val trips: AutoTrips? = null,
) {
    /** Puts a task on the day shown, at [minute]; a time already gone is fine, it is how what was done gets written. */
    fun placeAt(taskId: String, minute: Int) {
        val current = state.value ?: return
        place(listOf(taskId to minute), current.day)
    }

    /** Brings a task to the day shown without a time. */
    fun moveHere(taskId: String) {
        val day = state.value?.day ?: return
        scope.launch {
            val outcome = source.planAt(taskId, day, null)
            if (outcome is Outcome.Success) trips?.remove(setOf(taskId))
            queue.reportFailure(outcome)
        }
    }

    /** Confirms every proposed time of the day; blocks made for a goal stay proposals. */
    fun confirmAll() {
        val current = state.value ?: return
        val chosen =
            current.plan.blocks
                .filterNot { it.scored.candidate.forGoal }
                .map { it.scored.candidate.id to it.startMinute }
        place(chosen, current.day)
    }

    /** Keeps the priorities of the day as the user arranged them; an empty list goes back to the score. */
    fun arrange(ids: List<String>) {
        val day = state.value?.day ?: return
        scope.launch { source.setOrder(day, ids) }
    }

    /** Accepts the better time proposed for a placed task. */
    fun move(taskId: String, minute: Int) {
        val day = state.value?.day ?: return
        place(listOf(taskId to minute), day)
    }

    /** Moves the late tasks that have a day in the proposal; the others stay where they are. */
    fun applyReplanning() {
        val moves =
            state.value
                ?.replanning
                .orEmpty()
                .mapNotNull { move -> move.day?.let { move.candidate.id to it } }
                .toMap()
        if (moves.isEmpty()) return
        scope.launch {
            val outcome = source.reschedule(moves)
            if (outcome is Outcome.Success) {
                trips?.remove(moves.keys)
                queue.send(UserMessage(Res.string.planner_replan_done))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Takes a task out of the schedule: it leaves the calendar too. */
    fun unschedule(taskId: String) {
        scope.launch {
            val outcome = source.planAt(taskId, null, null)
            if (outcome is Outcome.Success) {
                trips?.remove(setOf(taskId))
                queue.send(UserMessage(Res.string.planner_unplaced))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun place(tasks: List<Pair<String, Int>>, day: LocalDate) {
        if (tasks.isEmpty()) return
        val shown = state.value
        scope.launch {
            val ids = tasks.mapTo(mutableSetOf()) { it.first }
            val failed =
                tasks
                    .map { (id, minute) -> source.planAt(id, day, minute) }
                    .firstOrNull { it !is Outcome.Success }
            if (failed != null) {
                queue.reportFailure(failed)
                return@launch
            }
            // The stored proposal of a task now fixed would show it twice.
            events
                .observeBetween(day, day)
                .first()
                .filter { it.taskId in ids && it.startDate == day && it.origin == EventOrigin.PLANNER }
                .forEach { queue.reportFailure(events.delete(it.id)) }
            if (trips != null && shown != null) {
                val removed = trips.remove(ids)
                queue.reportFailure(trips.insert(shown.confirmation(tasks, removed)))
            }
            queue.send(UserMessage(Res.string.planner_placed))
        }
    }
}
