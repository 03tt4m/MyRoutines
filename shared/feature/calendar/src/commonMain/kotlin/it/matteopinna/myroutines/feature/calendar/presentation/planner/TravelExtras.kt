package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.NearbyTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.nearbyTasks
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.travel_mode_bike
import it.matteopinna.myroutines.feature.calendar.resources.travel_mode_car
import it.matteopinna.myroutines.feature.calendar.resources.travel_mode_foot
import it.matteopinna.myroutines.feature.calendar.resources.travel_mode_other
import it.matteopinna.myroutines.feature.calendar.resources.travel_nearby
import it.matteopinna.myroutines.feature.calendar.resources.travel_nearby_task
import org.jetbrains.compose.resources.stringResource

private const val MAX_PLACES = 8

/** Routes asked to the service in one pass at most; what is already kept costs nothing (the quota is small). */
private const val MAX_LOOKUPS = 12

/** How each known trip between two places is made. */
internal suspend fun modesOf(book: TravelBook, byId: Map<String, Place>, routes: Set<Pair<String, String>>) =
    routes.associateWith { (from, to) ->
        val a = byId[from]
        val b = byId[to]
        if (a != null && b != null) book.modeOf(a, b) else null
    }

/**
 * For each place the day goes to, the tasks worth doing near it. [candidates] are only the tasks still to place
 * that day. A route already kept is used as it is; a missing one is asked to the service, up to [lookups] a pass.
 */
internal suspend fun nearbyGroups(
    book: TravelBook,
    byId: Map<String, Place>,
    candidates: List<Candidate>,
    hereIds: List<String>,
    homeId: String?,
    lookups: Int = MAX_LOOKUPS,
): List<Pair<String, List<NearbyTask>>> {
    val there = candidates.mapNotNull { it.placeId }.distinct().take(MAX_PLACES)
    val table = HashMap<Pair<String, String>, Int>()
    var asks = lookups
    for (here in (hereIds + listOfNotNull(homeId)).distinct()) {
        for (place in there.filter { it != here && it in byId }) {
            val a = byId[here]
            val b = byId[place]
            val minutes =
                if (a == null || b == null) {
                    null
                } else {
                    book.knownMinutes(a, b) ?: if (asks > 0 && a.address.isNotBlank() && b.address.isNotBlank()) {
                        asks--
                        book.minutes(a, b)
                    } else {
                        null
                    }
                }
            if (minutes != null) table[here to place] = minutes
        }
    }
    return hereIds.map { here ->
        byId[here]?.title.orEmpty() to nearbyTasks(candidates, here, homeId) { from, to -> table[from to to] }
    }
}

/** The trips the planner works out; a train, plane or ship typed in Luoghi keeps its own mode. */
private val WorkedOut = listOf(TravelMode.CAR, TravelMode.BIKE, TravelMode.FOOT)

/** How a trip is made: car, bike or on foot can be chosen here. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModeChips(mode: TravelMode?, onMode: (TravelMode) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        WorkedOut.forEach {
            FilterChip(selected = mode == it, onClick = { onMode(it) }, label = { Text(stringResource(it.label())) })
        }
        if (mode != null && !mode.calculated) {
            FilterChip(selected = true, onClick = {}, label = { Text(stringResource(Res.string.travel_mode_other)) })
        }
    }
}

private fun TravelMode.label() =
    when (this) {
        TravelMode.BIKE -> Res.string.travel_mode_bike
        TravelMode.FOOT -> Res.string.travel_mode_foot
        else -> Res.string.travel_mode_car
    }

/** What is worth doing near each place the day goes to: the tasks there, or a short ride away. */
@Composable
internal fun NearbySection(groups: List<Pair<String, List<NearbyTask>>>) {
    groups.filter { it.second.isNotEmpty() }.forEach { (place, tasks) ->
        Text(stringResource(Res.string.travel_nearby, place))
        tasks.forEach { Text(stringResource(Res.string.travel_nearby_task, it.candidate.title, it.minutes)) }
    }
}
