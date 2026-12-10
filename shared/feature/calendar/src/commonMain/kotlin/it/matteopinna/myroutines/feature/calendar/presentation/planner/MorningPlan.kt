package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_applied
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_updated
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * What happens to today's plan the first time it is seen each day: offered, written by itself or left alone,
 * according to the automation level. Writing by itself only adds blocks where the Planner had none, so Undo
 * brings back exactly what was there.
 *
 * Only the automatic level also keeps the applied blocks of the day shown up to date after every change.
 * A block the user moved is theirs and is left where it is.
 */
internal class MorningPlan(
    private val events: EventRepository,
    private val source: PlannerSource,
    private val zones: ZoneProvider,
    state: StateFlow<PlannerUiState?>,
    private val writer: PlanWriter,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private var handled: LocalDate? = null

    /** The last plan written again, so one that cannot be stored as proposed is not written forever. */
    private var rewritten: Pair<LocalDate, List<Pair<String, IntRange>>>? = null

    val shouldPropose: StateFlow<Boolean> =
        combine(source.observeAutomation(), source.observeLastProposeDate(), state) { level, answeredOn, current ->
            if (level == PlannerAutomation.AUTOMATIC && current != null && keepUpToDate(current)) {
                return@combine false
            }
            val due =
                level != PlannerAutomation.MANUAL && current != null && current.day == current.today &&
                    answeredOn != current.today && current.plan.blocks.isNotEmpty() && !current.saved
            due && !applyByItself(level, current!!)
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    private suspend fun applyByItself(level: PlannerAutomation, current: PlannerUiState): Boolean {
        val day = current.today
        val untouched = !hasBlocks(day)
        if (!level.appliesByItself(current.ranked.all { it.second != null }, untouched)) return false
        if (handled == day) return true
        handled = day
        val from = plannerStartMinute(day, current.now)
        val blocks = current.toPlannerEvents(zones.current())
        scope.launch {
            val outcome = events.replacePlannerBlocks(day, from, blocks)
            if (outcome is Outcome.Success) {
                source.setLastProposeDate(day)
                queue.send(
                    UserMessage(Res.string.planner_auto_applied, undo = {
                        scope.launch { events.replacePlannerBlocks(day, from, emptyList()) }
                    }),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
        return true
    }

    private suspend fun hasBlocks(day: LocalDate): Boolean =
        events.observeBetween(day, day).first().any { it.origin == EventOrigin.PLANNER && it.startDate == day }

    /** True when the day was already planned: its blocks follow the proposal, with nothing to offer. */
    private suspend fun keepUpToDate(current: PlannerUiState): Boolean {
        if (!current.canPlan || !hasBlocks(current.day)) return false
        val plan = current.plan.blocks.map { it.scored.candidate.id to it.startMinute..it.endMinute }
        if (current.saved || rewritten == current.day to plan) return true
        rewritten = current.day to plan
        writer.write(Res.string.planner_auto_updated)
        return true
    }

    /** Applies the offer; it counts as answered only once the blocks are stored. */
    fun apply() = writer.write(onStored = { source.setLastProposeDate(it) })

    /** Hides the offer until tomorrow. */
    fun dismiss(today: LocalDate) {
        scope.launch { source.setLastProposeDate(today) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
