package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.datetime.LocalDate

/** A commitment that says where it is: a task there, or close by, is best done next to it. */
data class PlaceAnchor(
    val startMinute: Int,
    val place: String,
    val endMinute: Int = startMinute,
)

/** The commitments of [day] that say where they are. */
fun List<CalendarItem>.placeAnchors(day: LocalDate): List<PlaceAnchor> =
    filter {
        it.takesPlanTime && it.location.isNotBlank() && !it.proposed &&
            it.type in setOf(ItemType.EVENT, ItemType.GOOGLE) && it.touches(day)
    }.map {
        val minutes = it.minutesOn(day)
        PlaceAnchor(minutes.first, it.location.trim(), minutes.last)
    }

/** A place a task can be done from: its own ([minutes] 0) or one that close to it. */
data class PlaceSpot(
    val title: String,
    val address: String = "",
    val minutes: Int = 0,
)

/**
 * Whether [location], as a commitment wrote it, is this place: its name or its address, which is what the
 * app writes on Google, also with more around it ("Palestra, Via Roma 1", "Via Roma 1, 60035 Jesi").
 */
fun isSamePlace(location: String, title: String, address: String): Boolean {
    val text = location.trim().lowercase()
    val name = title.trim().lowercase()
    val street = address.trim().lowercase()
    if (text.isEmpty()) return false
    return text == name || (name.isNotEmpty() && text.startsWith("$name,")) ||
        (street.isNotEmpty() && street in text)
}
