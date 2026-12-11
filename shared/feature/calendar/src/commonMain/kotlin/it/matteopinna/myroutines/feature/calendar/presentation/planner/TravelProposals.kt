package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.HOME
import it.matteopinna.myroutines.feature.calendar.data.InsertedTrips
import it.matteopinna.myroutines.feature.calendar.data.covers
import it.matteopinna.myroutines.feature.calendar.data.named
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.NearbyTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelStop
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.travelLegs
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.travel_approve
import it.matteopinna.myroutines.feature.calendar.resources.travel_approve_title
import it.matteopinna.myroutines.feature.calendar.resources.travel_button
import it.matteopinna.myroutines.feature.calendar.resources.travel_close
import it.matteopinna.myroutines.feature.calendar.resources.travel_insert
import it.matteopinna.myroutines.feature.calendar.resources.travel_leg
import it.matteopinna.myroutines.feature.calendar.resources.travel_leg_unknown
import it.matteopinna.myroutines.feature.calendar.resources.travel_none
import it.matteopinna.myroutines.feature.calendar.resources.travel_start_place
import it.matteopinna.myroutines.feature.calendar.resources.travel_unknown_places
import it.matteopinna.myroutines.feature.calendar.resources.travel_wake
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val TRIP_KEY = "trip-"

/** The trips the day would need, not yet approved, with what the dialog shows about them. */
internal class TravelProposals(
    val places: List<Place>,
    val start: Place?,
    val legs: List<TravelLeg>,
    val unknown: List<String>,
    val modes: Map<Pair<String, String>, TravelMode?>,
    val nearby: List<Pair<String, List<NearbyTask>>>,
    val onMode: (TravelLeg, TravelMode) -> Unit,
) {
    private val titles = places.associate { it.id to it.title }

    /** The trips with a known time, drawn on the day as proposals. */
    fun items(day: LocalDate): List<CalendarItem> =
        legs.mapNotNull { leg ->
            val depart = leg.departMinute ?: return@mapNotNull null
            CalendarItem(
                key = TRIP_KEY + leg.arriveMinute,
                // Not stored yet: nothing to drag or to open in the Calendar.
                ref = ItemRef.Reserved(day, depart, leg.arriveMinute),
                type = ItemType.TRAVEL,
                title = "${titles[leg.fromId]} → ${titles[leg.toId]}",
                start = day.atTime(depart.toTime()),
                end = day.atTime(leg.arriveMinute.toTime()),
                allDay = false,
                location = titles[leg.toId].orEmpty(),
                proposed = true,
            )
        }

    /** The proposed trip [item] stands for, if it is one. */
    fun legOf(item: CalendarItem): TravelLeg? =
        legs.firstOrNull { item.proposed && item.key == TRIP_KEY + it.arriveMinute }
}

@Composable
internal fun rememberTravelProposals(current: PlannerUiState): TravelProposals {
    val repository = koinInject<PlaceRepository>()
    val book = koinInject<TravelBook>()
    val inserted = koinInject<InsertedTrips>()
    // A trip written for a task and then deleted is not proposed again.
    val written by remember { inserted.observe() }.collectAsStateWithLifecycle(emptyList())
    val places by remember { repository.observeAllPlaces() }.collectAsStateWithLifecycle(emptyList())
    val situation = current.situation
    val start =
        places.firstOrNull { it.id == situation.startPlaceId }
            ?: places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }
    // A proposed task at a place counts too: the trip is made before it.
    val timed = current.timeline.filter { !it.allDay && it.start.date == current.day }
    val arrivals = timed.filter { it.type == ItemType.TRAVEL }.mapTo(mutableSetOf()) { it.end.time.minuteOfDay() }
    // No trip towards what the user is not going to.
    val visits =
        timed.filter { it.type != ItemType.TRAVEL && it.location.isNotBlank() && it.presence != Presence.ABSENT }
    val stops =
        visits.mapNotNull { item ->
            places.named(item.location)?.let { TravelStop(item.start.time.minuteOfDay(), it.id) }
        }
    val unknown = visits.filter { places.named(it.location) == null }.map { it.location }.distinct()
    var legs by remember { mutableStateOf(emptyList<TravelLeg>()) }
    var modes by remember { mutableStateOf(emptyMap<Pair<String, String>, TravelMode?>()) }
    var nearby by remember { mutableStateOf(emptyList<Pair<String, List<NearbyTask>>>()) }
    var again by remember { mutableStateOf(0) }
    // Only what is still to place that day is looked at: its places are the ones worth a route.
    val ranked = current.ranked.filter { it.second == null }.map { it.first.candidate }
    LaunchedEffect(start?.id, stops, arrivals, places, again, ranked, current.revision, written) {
        val pairs = (listOfNotNull(start?.id) + stops.sortedBy { it.startMinute }.map { it.placeId }).zipWithNext()
        val byId = places.associateBy { it.id }
        val known =
            pairs.filter { it.first != it.second }.associateWith { (from, to) ->
                val a = byId[from]
                val b = byId[to]
                if (a != null && b != null) book.minutes(a, b) else null
            }
        val nowMinute = if (current.day == current.today) current.now.time.minuteOfDay() else 0
        modes = modesOf(book, byId, known.keys)
        val home = places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }
        nearby =
            nearbyGroups(book, byId, ranked, stops.map { it.placeId }.distinct().filter { it != home?.id }, home?.id)
        legs =
            travelLegs(start?.id, stops, arrivals) { from, to -> known[from to to] }
                .filter { it.arriveMinute > nowMinute }
                .filterNot { written.covers(current.day, it) }
    }
    val scope = rememberCoroutineScope()
    val byId = places.associateBy { it.id }
    val shown = if (current.canPlan) legs else emptyList()
    return TravelProposals(places, start, shown, unknown, modes, nearby) { leg, mode ->
        val a = byId[leg.fromId]
        val b = byId[leg.toId]
        if (a != null && b != null) scope.launch { book.switchMode(a, b, mode).also { again++ } }
    }
}

/** One proposed trip, written to the calendar only on the user's yes. */
@Composable
internal fun ApproveTripDialog(
    current: PlannerUiState,
    travel: TravelProposals,
    leg: TravelLeg,
    onDismiss: () -> Unit,
) {
    val events = koinInject<EventRepository>()
    val zones = koinInject<ZoneProvider>()
    val scope = rememberCoroutineScope()
    val titles = travel.places.associate { it.id to it.title }
    val depart = leg.departMinute ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.travel_approve_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.travel_leg,
                    depart.toTime().toString(),
                    leg.arriveMinute.toTime().toString(),
                    titles[leg.fromId].orEmpty(),
                    titles[leg.toId].orEmpty(),
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch { events.saveTrips(listOf(leg), titles, current.day, zones.current()) }
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.travel_approve)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.travel_close)) } },
    )
}
