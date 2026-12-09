package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.NearbyTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelStop
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.travelLegs
import it.matteopinna.myroutines.feature.calendar.resources.Res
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val HOME = "casa"

private fun clock(minute: Int) = minute.toTime().toString()

/** Wake-up time, where the day starts and the trips to insert, asked before writing them. */
@Composable
internal fun TravelCard(current: PlannerUiState, onSituation: (DaySituation) -> Unit) {
    if (!current.canPlan) return
    val repository = koinInject<PlaceRepository>()
    val book = koinInject<TravelBook>()
    val places by remember { repository.observeAllPlaces() }.collectAsStateWithLifecycle(emptyList())
    val situation = current.situation
    val start =
        places.firstOrNull { it.id == situation.startPlaceId }
            ?: places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }
    // A proposed task at a place counts too: the trip is made before it.
    val timed = current.timeline.filter { !it.allDay && it.start.date == current.day }
    val arrivals = timed.filter { it.type == ItemType.TRAVEL }.mapTo(mutableSetOf()) { it.end.time.minuteOfDay() }
    val visits = timed.filter { it.type != ItemType.TRAVEL && it.location.isNotBlank() }
    val stops =
        visits.mapNotNull { item ->
            places.named(item.location)?.let { TravelStop(item.start.time.minuteOfDay(), it.id) }
        }
    val unknown = visits.filter { places.named(it.location) == null }.map { it.location }.distinct()
    var legs by remember { mutableStateOf(emptyList<TravelLeg>()) }
    var modes by remember { mutableStateOf(emptyMap<Pair<String, String>, TravelMode?>()) }
    var nearby by remember { mutableStateOf(emptyList<Pair<String, List<NearbyTask>>>()) }
    var again by remember { mutableStateOf(0) }
    val ranked = current.ranked.map { it.first.candidate }
    LaunchedEffect(start?.id, stops, arrivals, places, again) {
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
    }
    var open by remember { mutableStateOf(false) }
    StartPlaceMenu(places, start?.id) { onSituation(situation.copy(startPlaceId = it)) }
    TextButton(onClick = { open = true }) { Text(stringResource(Res.string.travel_button, legs.size)) }
    val scope = rememberCoroutineScope()
    val byId = places.associateBy { it.id }
    if (open) {
        TravelDialog(current, places, start, legs, unknown, modes, nearby, onSituation, onMode = { leg, mode ->
            val a = byId[leg.fromId]
            val b = byId[leg.toId]
            if (a != null && b != null) scope.launch { book.switchMode(a, b, mode).also { again++ } }
        }) { open = false }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelDialog(
    current: PlannerUiState,
    places: List<Place>,
    start: Place?,
    legs: List<TravelLeg>,
    unknown: List<String>,
    modes: Map<Pair<String, String>, TravelMode?>,
    nearby: List<Pair<String, List<NearbyTask>>>,
    onSituation: (DaySituation) -> Unit,
    onMode: (TravelLeg, TravelMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val events = koinInject<EventRepository>()
    val zones = koinInject<ZoneProvider>()
    val scope = rememberCoroutineScope()
    val situation = current.situation
    var wake by remember(current.day) { mutableStateOf(situation.wakeMinute?.let(::clock).orEmpty()) }
    val titles = places.associate { it.id to it.title }
    val known = legs.filter { it.minutes != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                OutlinedTextField(
                    value = wake,
                    onValueChange = { text ->
                        wake = text
                        val minute = parseWake(text)
                        if (minute != null || text.isBlank()) onSituation(situation.copy(wakeMinute = minute))
                    },
                    label = { Text(stringResource(Res.string.travel_wake)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(Res.string.travel_start_place))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    places.forEach { place ->
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = place.id == start?.id,
                            onClick = { onSituation(situation.copy(startPlaceId = place.id)) },
                            label = { Text(place.title) },
                        )
                    }
                }
                if (legs.isEmpty()) Hint(stringResource(Res.string.travel_none))
                legs.forEach { leg ->
                    val from = titles[leg.fromId].orEmpty()
                    val to = titles[leg.toId].orEmpty()
                    val depart = leg.departMinute
                    Text(
                        if (depart == null) {
                            stringResource(Res.string.travel_leg_unknown, from, to)
                        } else {
                            stringResource(Res.string.travel_leg, clock(depart), clock(leg.arriveMinute), from, to)
                        },
                    )
                    if (depart != null) ModeChips(modes[leg.fromId to leg.toId]) { onMode(leg, it) }
                }
                NearbySection(nearby)
                if (unknown.isNotEmpty()) {
                    Hint(stringResource(Res.string.travel_unknown_places, unknown.joinToString(", ")))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = known.isNotEmpty(),
                onClick = {
                    scope.launch { events.saveTrips(known, titles, current.day, zones.current()) }
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.travel_insert)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.travel_close)) } },
    )
}
