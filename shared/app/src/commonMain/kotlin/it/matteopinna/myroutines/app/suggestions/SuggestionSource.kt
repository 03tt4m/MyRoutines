package it.matteopinna.myroutines.app.suggestions

import it.matteopinna.myroutines.app.features.Feature
import it.matteopinna.myroutines.app.features.FeatureFlags
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** Reads the usage on this device, offers what follows from it and applies what the user accepts. */
class SuggestionSource(
    private val database: MyRoutinesDatabase,
    private val events: EventRepository,
    private val planner: PlannerSource,
    private val flags: FeatureFlags,
    private val store: KeyValueStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) {
    suspend fun current(): List<SettingSuggestion> = Suggestions.of(usage(), dismissed())

    suspend fun accept(suggestion: SettingSuggestion) {
        when (suggestion) {
            SettingSuggestion.AssistedPlanner -> planner.setAutomation(PlannerAutomation.ASSISTED)
            is SettingSuggestion.HideArea -> flags.setOn(suggestion.feature, on = false)
        }
    }

    suspend fun dismiss(suggestion: SettingSuggestion) =
        store.put(DISMISSED, (dismissed() + suggestion.id).joinToString(","))

    private suspend fun dismissed(): Set<String> =
        store
            .observe(DISMISSED)
            .first()
            .orEmpty()
            .split(',')
            .filterTo(mutableSetOf()) { it.isNotEmpty() }

    private suspend fun usage(): Usage {
        val today = clock.today(zones.current())
        val blocks = events.observeBetween(today.minus(WINDOW_DAYS, DateTimeUnit.DAY), today).first()
        val off = flags.observeOff().first()
        return withContext(dispatchers.io) {
            val tasks = database.taskQueries.selectTopLevel().executeAsList()
            val settled = (clock.now() - WINDOW_DAYS.days).toEpochMilliseconds()
            val unused =
                buildSet {
                    if (database.goalQueries
                            .selectAll()
                            .executeAsList()
                            .isEmpty()
                    ) {
                        add(Feature.GOALS)
                    }
                    if (database.routineQueries
                            .selectAll()
                            .executeAsList()
                            .isEmpty()
                    ) {
                        add(Feature.ROUTINES)
                    }
                    if (database.projectQueries
                            .selectAll()
                            .executeAsList()
                            .isEmpty()
                    ) {
                        add(Feature.PROJECTS)
                    }
                }
            Usage(
                plannedDays =
                    blocks
                        .filter { it.origin == EventOrigin.PLANNER }
                        .map { it.startDate }
                        .distinct()
                        .size,
                plannerIsManual = planner.observeAutomation().first() == PlannerAutomation.MANUAL,
                settledIn = tasks.size >= SETTLED_TASKS && tasks.any { it.created_at < settled },
                unused = unused - off,
            )
        }
    }

    companion object {
        const val DISMISSED = "suggestions.dismissed"
        private const val WINDOW_DAYS = 14
        private const val SETTLED_TASKS = 10
    }
}
