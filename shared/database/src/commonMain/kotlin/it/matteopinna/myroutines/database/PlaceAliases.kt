package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.travel.canBePlace
import it.matteopinna.myroutines.core.travel.isSamePlace
import it.matteopinna.myroutines.core.travel.placeKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** The saved place each location written on Google stands for, and those still waiting for an address. */
class PlaceAliases(
    private val database: MyRoutinesDatabase,
    private val ids: IdGenerator,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val queries get() = database.placeAliasQueries

    /** From [placeKey] of a location to the name of its place. */
    fun observeTitles(): Flow<Map<String, String>> =
        queries
            .selectTitles()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.associate { it.location to it.title } }

    /** The locations of the events to come that no service could place: their address is written by hand. */
    fun observeWaiting(): Flow<List<String>> {
        val coming =
            queries
                .selectComingLocations(clock.now().toEpochMilliseconds())
                .asFlow()
                .mapToList(dispatchers.io)
        val known = queries.selectAll().asFlow().mapToList(dispatchers.io)
        val places =
            database.placeQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io)
        return combine(coming, known, places) { locations, aliases, saved ->
            val waiting =
                aliases
                    .filter { it.place_id == null && it.ignored == 0L }
                    .mapTo(mutableSetOf()) { it.location }
            locations
                .distinctBy(::placeKey)
                .filter { text -> placeKey(text) in waiting }
                .filterNot { text -> saved.any { isSamePlace(text, it.title, it.address) } }
        }
    }

    /** The locations of the events to come that nothing was done with yet. */
    fun unplaced(): List<String> {
        val saved = database.placeQueries.selectAll().executeAsList()
        return queries
            .selectComingLocations(clock.now().toEpochMilliseconds())
            .executeAsList()
            .distinctBy(::placeKey)
            .filter(::canBePlace)
            .filter { queries.selectByLocation(placeKey(it)).executeAsOneOrNull() == null }
            .filterNot { text -> saved.any { isSamePlace(text, it.title, it.address) } }
    }

    /** How many locations were looked up in the last 24 hours, for the daily limit. */
    fun addedToday(): Long = queries.countSince(clock.now().toEpochMilliseconds() - DAY_MS).executeAsOne()

    /** [placeId] null: no address was found for [location]. */
    suspend fun remember(location: String, placeId: String?) = put(location, placeId, ignored = false)

    /** [location] is not a place: it is not asked about again. */
    suspend fun ignore(location: String) = put(location, null, ignored = true)

    private suspend fun put(location: String, placeId: String?, ignored: Boolean) {
        withContext(dispatchers.io) {
            database.transaction {
                val key = placeKey(location)
                val flag = if (ignored) 1L else 0L
                val now = clock.now().toEpochMilliseconds()
                if (queries.selectByLocation(key).executeAsOneOrNull() == null) {
                    queries.insert(ids.newId(), key, placeId, flag, now, now)
                } else {
                    queries.update(placeId = placeId, ignored = flag, updatedAt = now, location = key)
                }
            }
        }
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}
