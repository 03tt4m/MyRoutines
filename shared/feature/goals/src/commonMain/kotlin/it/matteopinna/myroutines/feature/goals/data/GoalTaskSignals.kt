package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.goals.domain.GoalEvaluator
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPushes
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

internal class GoalTaskSignals(
    private val repository: GoalRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : GoalSignals {
    override fun observeTaskPushes(): Flow<Map<String, GoalPush>> =
        statuses().map(GoalPushes::byTask).distinctUntilChanged()

    override fun observeGoalsNeedingTime(): Flow<List<GoalPush>> =
        statuses().map(GoalPushes::needingTime).distinctUntilChanged()

    private fun statuses(): Flow<List<GoalStatus>> {
        val zone = zones.current()
        return repository.observeAll(zone).map { all ->
            val today = clock.today(zone)
            // Subgoals are evaluated inside their compound goal, as on the Goals screen.
            val compounds = all.filter { it.goal.kind == GoalKind.COMPOUND }.mapTo(mutableSetOf()) { it.goal.id }
            all.filter { it.goal.parentId !in compounds }.map { GoalEvaluator.evaluate(it, today) }
        }
    }
}
