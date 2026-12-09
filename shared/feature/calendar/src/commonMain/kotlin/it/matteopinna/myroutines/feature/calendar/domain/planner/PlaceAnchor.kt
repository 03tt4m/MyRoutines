package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.datetime.LocalDate

/** A commitment at a named place: a task of the same place is best done just before it, while the user is there. */
data class PlaceAnchor(
    val startMinute: Int,
    val place: String,
)

/** The commitments of [day] that say where they are. */
fun List<CalendarItem>.placeAnchors(day: LocalDate): List<PlaceAnchor> =
    filter {
        it.takesPlanTime && it.location.isNotBlank() && !it.proposed &&
            it.type in setOf(ItemType.EVENT, ItemType.GOOGLE) && it.touches(day)
    }.map { PlaceAnchor(it.minutesOn(day).first, it.location.trim()) }
