package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Everything the calendar shows on [days]: own events, other items and reserved times, in order. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun shownItems(
    days: Flow<List<LocalDate>>,
    events: EventRepository,
    feed: CalendarFeed,
    reserved: ReservedTimes,
    zone: () -> TimeZone,
): Flow<List<CalendarItem>> =
    days.flatMapLatest { shown ->
        val from = shown.first()
        val to = shown.last()
        val currentZone = zone()
        combine(
            events.observeBetween(from.minus(1, DateTimeUnit.DAY), to.plus(1, DateTimeUnit.DAY)).map { list ->
                list.flatMap { it.toItems(from, to, currentZone) }
            },
            feed.observe(from, to, currentZone),
            reserved.items(shown),
        ) { own, others, held ->
            (own + others + held).sortedWith(compareBy({ !it.allDay }, { it.start }, { it.title }))
        }
    }
