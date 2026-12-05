package it.matteopinna.myroutines.feature.calendar.presentation.review

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Everything the weekly page reads for the week starting at [start]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WeekDataSource(
    private val events: EventRepository,
    private val feed: CalendarFeed,
    private val source: PlannerSource,
    private val reviews: ReviewRepository,
    private val zones: ZoneProvider,
) {
    fun observe(start: LocalDate): Flow<WeekData> {
        val end = start.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        val days = (0 until DAYS_IN_WEEK).map { start.plus(it, DateTimeUnit.DAY) }
        val profiles = combine(days.map { source.observeProfile(it) }) { it.toList() }
        val availability =
            profiles.flatMapLatest { list ->
                combine(list.distinct().map { profile -> source.observeAvailability(profile).map { profile to it } }) {
                    it.toMap()
                }
            }
        return combine(
            events.observeBetween(start, end),
            feed.observe(start, end, zones.current()),
            profiles,
            availability,
            reviews.observe(ReviewKind.WEEK, start),
        ) { list, items, p, a, saved ->
            WeekData(start, saved, list, items, p, a)
        }
    }
}
