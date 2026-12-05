package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val CONFLICT_DEBOUNCE_MS = 150L

/**
 * The conflicts of a draft as it changes. [probe] keeps only what moves a conflict, so that other edits do
 * not ask again; [own] recognises the stored item the draft comes from.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun ConflictFinder.follow(
    draft: Flow<CalendarEvent?>,
    own: (ItemRef) -> Boolean,
    probe: (CalendarEvent) -> CalendarEvent,
): Flow<ConflictCheck> =
    draft
        .filterNotNull()
        .map(probe)
        .distinctUntilChanged()
        .debounce(CONFLICT_DEBOUNCE_MS)
        .flatMapLatest { observe(it, own) }
