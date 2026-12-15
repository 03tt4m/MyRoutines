package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.designsystem.component.FieldCaption
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.feature.calendar.data.HOME
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import it.matteopinna.myroutines.feature.calendar.presentation.PlaceChips
import it.matteopinna.myroutines.feature.calendar.presentation.savedPlaces
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.travel_from
import it.matteopinna.myroutines.feature.calendar.resources.travel_time_unknown
import it.matteopinna.myroutines.feature.calendar.resources.travel_to
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * From where and to where a trip goes, among the saved places. A new trip leaves from where the day has the
 * user at that hour ([whereAt]), or from home, and goes home from anywhere else: "torna a casa" in one tap.
 * Its length follows from the time the route takes, with its margin, as in the full editor.
 */
@Composable
internal fun TripLines(
    draft: QuickDraft,
    creating: Boolean,
    whereAt: (QuickDraft) -> String?,
    onDraft: (QuickDraft) -> Unit,
) {
    val places = savedPlaces()
    val book = koinInject<TravelBook>()
    val current by rememberUpdatedState(draft)
    val update by rememberUpdatedState(onDraft)
    var unknown by remember { mutableStateOf(false) }
    val opened = remember { draft.from to draft.place }
    LaunchedEffect(places) {
        if (places.isEmpty()) return@LaunchedEffect
        val home = places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }?.title.orEmpty()
        val from = current.from.ifBlank { whereAt(current) ?: home }
        val to = current.place.ifBlank { home.takeIf { it != from }.orEmpty() }
        if (from != current.from || to != current.place) update(current.copy(from = from, place = to))
    }
    LaunchedEffect(draft.from, draft.place, places) {
        // A trip already in the calendar keeps its length until one of its places changes.
        if (!creating && (draft.from to draft.place) == opened) return@LaunchedEffect
        val start = places.firstOrNull { it.title == draft.from } ?: return@LaunchedEffect
        val end = places.firstOrNull { it.title == draft.place } ?: return@LaunchedEffect
        val minutes = book.minutes(start, end)?.let(::withMargin)
        unknown = minutes == null
        if (minutes != null && minutes != current.minutes) update(current.copy(minutes = minutes))
    }
    FieldCaption(stringResource(Res.string.travel_from))
    PlaceChips(places, draft.from) { update(current.copy(from = it.title)) }
    FieldCaption(stringResource(Res.string.travel_to))
    PlaceChips(places, draft.place) { update(current.copy(place = it.title)) }
    if (unknown) Hint(stringResource(Res.string.travel_time_unknown))
}
