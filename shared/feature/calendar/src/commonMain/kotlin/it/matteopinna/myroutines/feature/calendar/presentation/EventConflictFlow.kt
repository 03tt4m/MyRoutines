package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val CONFLICT_DEBOUNCE_MS = 150L

/** The conflicts of a draft as it changes; title and repetition do not move it, so they do not ask again. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun ConflictFinder.follow(
    draft: Flow<CalendarEvent?>,
    eventId: String,
): Flow<ConflictCheck> =
    draft
        .filterNotNull()
        .map { it.copy(title = "x", recurrence = it.recurrence.copy(frequency = Frequency.NONE)) }
        .distinctUntilChanged()
        .debounce(CONFLICT_DEBOUNCE_MS)
        .flatMapLatest { probe -> observe(probe, eventRef(eventId)) }
