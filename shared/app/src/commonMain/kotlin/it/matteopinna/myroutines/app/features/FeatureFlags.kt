package it.matteopinna.myroutines.app.features

import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.analytics.data.StoreStatisticsLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The areas that can be switched off, with the pages each one owns (ADR 0039). Data is never touched. */
enum class Feature(
    val destinations: Set<Destination>,
) {
    PLANNER(setOf(Destination.PLANNER, Destination.WEEK, Destination.REVIEW)),
    PROJECTS(setOf(Destination.PROJECTS)),
    GOALS(setOf(Destination.GOALS)),
    CALENDAR(setOf(Destination.CALENDAR)),
    TIMER(setOf(Destination.TIMER)),
    ROUTINES(setOf(Destination.ROUTINES)),
    STATISTICS(setOf(Destination.STATISTICS)),
    CHECKLIST(setOf(Destination.CHECKLIST)),
    PLACES(setOf(Destination.PLACES)),
}

/** Which areas are off, and whether the points are on. Shared by every device. */
class FeatureFlags(
    private val store: KeyValueStore,
) {
    fun observeOff(): Flow<Set<Feature>> =
        store.observe(OFF).map { raw ->
            val names = raw.orEmpty().split(',')
            Feature.entries.filterTo(mutableSetOf()) { it.name in names }
        }

    suspend fun setOn(feature: Feature, on: Boolean) {
        val off = observeOff().first()
        val next = if (on) off - feature else off + feature
        store.put(OFF, next.joinToString(",") { it.name })
    }

    fun observeGamification(): Flow<Boolean> = store.observe(StoreStatisticsLayout.GAMIFICATION).map { it == "true" }

    suspend fun setGamification(on: Boolean) = store.put(StoreStatisticsLayout.GAMIFICATION, on.toString())

    companion object {
        const val OFF = "features.off"
    }
}
