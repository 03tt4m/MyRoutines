package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.PlannerTrips
import it.matteopinna.myroutines.feature.calendar.data.TripNotice
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_overlap_approve
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_insert
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_move
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_no_time
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_over
import it.matteopinna.myroutines.feature.calendar.resources.planner_trip_over_way
import it.matteopinna.myroutines.feature.calendar.resources.trip_notices_hide
import it.matteopinna.myroutines.feature.calendar.resources.trip_notices_show
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * One thing that does not work with getting around, with the ways out: [onMove] moves what is in the way
 * to a time that works, [onInsert] puts the missing trip in the calendar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TripWarning(
    notice: TripNotice,
    onMove: ((CalendarItem, Int) -> Unit)? = null,
    onInsert: (() -> Unit)? = null,
    onApprove: (() -> Unit)? = null,
) {
    Column {
        Warning(alertText(notice.alert), AppTheme.semanticColors.warning)
        val item = notice.move
        val to = notice.toMinute
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            if (onMove != null && item != null && to != null) {
                TextButton(onClick = { onMove(item, to - item.minutesOn(item.start.date).first) }) {
                    Text(stringResource(Res.string.planner_trip_move, item.title, timeText(to.toTime())))
                }
            }
            if (onInsert != null) {
                TextButton(onClick = onInsert) { Text(stringResource(Res.string.planner_trip_insert)) }
            }
            if (onApprove != null) {
                TextButton(onClick = onApprove) { Text(stringResource(Res.string.planner_overlap_approve)) }
            }
        }
    }
}

@Composable
private fun alertText(alert: TripAlert): String =
    when (alert) {
        is TripAlert.NoTime -> {
            stringResource(
                Res.string.planner_trip_no_time,
                alert.from,
                alert.to,
                durationText(alert.needed),
                durationText(alert.available),
            )
        }

        is TripAlert.OverTrip -> {
            stringResource(Res.string.planner_trip_over, alert.title, alert.trip)
        }

        is TripAlert.OverWay -> {
            stringResource(Res.string.planner_trip_over_way, alert.title, alert.destination)
        }
    }

/** The alerts of the days on screen, folded into one line until asked for. */
@Composable
internal fun TripNoticeBar(
    notices: Map<LocalDate, List<TripNotice>>,
    today: LocalDate,
    onMove: (CalendarItem, Int) -> Unit,
    onApprove: (LocalDate, TripNotice) -> Unit,
) {
    val count = notices.values.sumOf { it.size }
    if (count == 0) return
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = AppTheme.spacing.cardPadding)) {
        TextButton(onClick = { open = !open }) {
            Text(
                stringResource(
                    if (open) Res.string.trip_notices_hide else Res.string.trip_notices_show,
                    count,
                ),
            )
        }
        if (!open) return@Column
        Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
            notices.entries.sortedBy { it.key }.filter { it.value.isNotEmpty() }.forEach { (day, list) ->
                Text(shortDateLabel(day, today))
                list.forEach { notice -> TripWarning(notice, onMove, onApprove = { onApprove(day, notice) }) }
            }
        }
    }
}

private const val DAYS_SHOWN = 7

/** The alerts of the days on screen; none for views of more than a week. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun tripNoticesFor(
    days: Flow<List<LocalDate>>,
    items: Flow<List<CalendarItem>>,
    source: PlannerSource,
    places: PlaceRepository?,
    now: Flow<LocalDateTime>,
): Flow<Map<LocalDate, List<TripNotice>>> =
    days.flatMapLatest { shown ->
        if (places == null || shown.size > DAYS_SHOWN) {
            flowOf(emptyMap())
        } else {
            observeTripNotices(shown, items, source, places, now)
        }
    }

/** The alerts of [days], worked out from [items] as the Planner does. */
private fun observeTripNotices(
    days: List<LocalDate>,
    items: Flow<List<CalendarItem>>,
    source: PlannerSource,
    places: PlaceRepository,
    now: Flow<LocalDateTime>,
): Flow<Map<LocalDate, List<TripNotice>>> {
    val trips = combine(places.observeAllPlaces(), places.observeMovements(), ::PlannerTrips)
    val settings =
        combine(
            days.map { day ->
                combine(
                    source.observeSituation(day),
                    source.observeBlockedHours(day),
                    source.observeRest(day),
                ) { situation, blocked, rest ->
                    Triple(day, situation.startPlaceId, blocked + rest?.ranges().orEmpty())
                }
            },
        ) { it.toList() }
    return combine(items, trips, source.observeScheduled(), settings, now) { list, known, scheduled, perDay, time ->
        val taskPlaces = known.placesOf(scheduled)
        perDay.associate { (day, start, kept) ->
            val from = plannerStartMinute(day, time)
            day to known.alertsOf(day, list, start, taskPlaces, from, kept)
        }
    }
}
