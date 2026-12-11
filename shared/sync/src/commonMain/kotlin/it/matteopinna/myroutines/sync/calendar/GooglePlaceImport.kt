package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.addressKey
import it.matteopinna.myroutines.core.travel.addressLine
import it.matteopinna.myroutines.core.travel.placeTitle
import it.matteopinna.myroutines.core.travel.surePlace
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.PlaceRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Locations looked up in a day at most: well inside the free month of Places (ADR 0050, ADR 0051). */
internal const val DAILY_PLACE_SEARCHES = 40

/** After a service says no or does not answer, nothing is asked for this long. */
private val PAUSE = 6.hours

/**
 * Turns the locations written on the Google events to come into places of the app (ADR 0051): the saved place
 * with the same address, a new one when the search is sure of it, otherwise a note to write it by hand.
 */
class GooglePlaceImport(
    private val database: MyRoutinesDatabase,
    private val places: PlaceRepository,
    private val aliases: PlaceAliases,
    private val search: PlaceSearch,
    private val clock: Clock,
) {
    private var pausedUntil: Instant? = null

    suspend fun run() {
        if (!search.available || pausedUntil?.let { clock.now() < it } == true) return
        val left = DAILY_PLACE_SEARCHES - aliases.addedToday()
        if (left <= 0) return
        for (location in aliases.unplaced().take(left.toInt())) {
            val result = search.find(location.trim())
            if (result !is PlaceSearchResult.Found) {
                pausedUntil = clock.now() + PAUSE
                return
            }
            place(location, surePlace(location, result.hits))
        }
    }

    private suspend fun place(location: String, hit: PlaceHit?) {
        if (hit == null) {
            aliases.remember(location, null)
            return
        }
        val address = hit.addressLine()
        val saved = database.placeQueries.selectAll().executeAsList()
        val same = saved.firstOrNull { addressKey(it.address) == addressKey(address) }
        if (same != null) {
            aliases.remember(location, same.id)
            return
        }
        val short = placeTitle(location, hit)
        // A business already saved at another address: the whole text tells the two apart.
        val title = if (saved.any { it.title.equals(short, ignoreCase = true) }) location.trim() else short
        val added = places.savePlace(Place("", title, address, 0, 0, null, 0))
        if (added is Outcome.Success) aliases.remember(location, added.value)
    }
}
