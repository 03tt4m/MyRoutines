package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.PlannerPlacements
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.ReservedTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.WaitingTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private const val EVERY_DAY = "EVERY_DAY"

/** Kept-free times are device settings, like availability; the time of a task is written on the task. */
internal class SqlPlannerPlacements(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val dispatchers: AppDispatchers,
    private val tasks: TaskSync,
) : PlannerPlacements {
    /** A day of its own wins over the weekday, which wins over every day. */
    override fun observeBlockedHours(day: LocalDate): Flow<List<IntRange>> =
        combine(
            settings.observe(blockedKey(day.toString())),
            settings.observe(blockedKey(day.dayOfWeek.name)),
            settings.observe(blockedKey(EVERY_DAY)),
        ) { own, weekday, every -> BlockedHours.decode(own ?: weekday ?: every) }

    override fun observeReserved(day: LocalDate): Flow<List<ReservedTime>> =
        combine(
            settings.observe(blockedKey(day.toString())),
            settings.observe(blockedKey(day.dayOfWeek.name)),
            settings.observe(blockedKey(EVERY_DAY)),
        ) { own, weekday, every -> BlockedHours.decodeAll(own ?: weekday ?: every) }

    override fun observeBlockedNames(day: LocalDate): Flow<Map<IntRange, String>> =
        combine(
            settings.observe(blockedKey(day.toString())),
            settings.observe(blockedKey(day.dayOfWeek.name)),
            settings.observe(blockedKey(EVERY_DAY)),
        ) { own, weekday, every -> BlockedHours.decodeNames(own ?: weekday ?: every) }

    override suspend fun setBlockedHours(
        day: LocalDate,
        ranges: List<IntRange>,
        scope: BlockedScope,
        names: Map<IntRange, String>,
        locations: Map<IntRange, String>?,
    ) {
        val kept =
            locations
                ?: observeReserved(
                    day,
                ).first().filter { it.location.isNotEmpty() }.associate { it.range to it.location }
        val value = BlockedHours.encode(ranges, names, kept.filterKeys { it in ranges })
        val keys =
            when (scope) {
                BlockedScope.THIS_DAY -> listOf(day.toString())
                BlockedScope.THIS_WEEKDAY -> listOf(day.dayOfWeek.name)
                BlockedScope.EVERY_DAY -> DayOfWeek.entries.map { it.name } + EVERY_DAY
            }
        keys.forEach { settings.put(blockedKey(it), value) }
        // A wider choice also replaces what this day had of its own.
        if (scope != BlockedScope.THIS_DAY) settings.put(blockedKey(day.toString()), value)
    }

    override suspend fun planAt(taskId: String, day: LocalDate?, minute: Int?): Outcome<Unit> =
        database.write(dispatchers) {
            if (day == null) {
                tasks.setPlannedDate(taskId, null)
            } else {
                tasks.planAt(taskId, day.toString(), minute)
            }
        }

    override fun observeWaiting(): Flow<List<WaitingTask>> =
        database.taskQueries
            .selectWaiting()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.groupBy { it.id }.map { (id, own) ->
                    WaitingTask(id, own.first().title, own.map { it.blocker })
                }
            }

    private fun blockedKey(which: String) = "planner.blocked.$which"
}

/** Keys of the Planner's day situation in the settings store, shared with [CalendarRuleContextProvider]. */
internal object PlannerKeys {
    fun contexts(day: LocalDate): String = "planner.contexts.$day"

    fun energy(day: LocalDate): String = "planner.energy.$day"

    fun profile(day: LocalDate): String = "planner.profile.$day"

    fun wake(day: LocalDate): String = "planner.wake.$day"

    fun order(day: LocalDate): String = "planner.order.$day"

    fun startPlace(day: LocalDate): String = "planner.startPlace.$day"
}
