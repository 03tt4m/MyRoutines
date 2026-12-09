package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase

/** A saved place goes to Google with the address kept in Places; text typed by hand stays as it is. */
internal fun MyRoutinesDatabase.withAddress(location: String): String {
    val text = location.trim()
    val place =
        placeQueries
            .selectAll()
            .executeAsList()
            .firstOrNull { it.address.isNotBlank() && it.title.trim().equals(text, ignoreCase = true) }
    return place?.address?.trim() ?: text
}
