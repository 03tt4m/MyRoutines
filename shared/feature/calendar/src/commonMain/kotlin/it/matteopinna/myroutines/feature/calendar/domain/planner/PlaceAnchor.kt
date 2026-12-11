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
