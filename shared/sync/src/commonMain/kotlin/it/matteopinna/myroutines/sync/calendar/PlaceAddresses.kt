package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.MyRoutinesDatabase

/**
 * What goes to Google as the location. A saved place (matched by name) goes with the address kept in Places,
 * so that Google can find it; an address typed by hand, or a place with no address, goes as written.
 */
internal class PlaceAddresses(
    private val byName: Map<String, String>,
) {
    fun resolve(location: String): String {
        val text = location.trim()
        return byName[text.lowercase()] ?: text
    }

    companion object {
        fun load(database: MyRoutinesDatabase): PlaceAddresses =
            PlaceAddresses(
                database.placeQueries
                    .selectAll()
                    .executeAsList()
                    .filter { it.address.isNotBlank() }
                    .associate { it.title.trim().lowercase() to it.address.trim() },
            )
    }
}
